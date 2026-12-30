package ai.workflowmanagement.service;

import ai.workflowmanagement.config.AgentProperties;
import ai.workflowmanagement.domain.ExecutionLog;
import ai.workflowmanagement.domain.ExecutionResult;
import ai.workflowmanagement.domain.Issue;
import ai.workflowmanagement.domain.Project;
import ai.workflowmanagement.repository.ExecutionLogRepository;
import ai.workflowmanagement.repository.IssueRepository;
import ai.workflowmanagement.repository.ProjectRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Claude as the execution engine: when an issue assigned to AGENT enters an
 * auto-start status (see IssueService.AUTO_START_STATUS_KEYS), this runs the
 * issue through the Anthropic Messages API and routes the result back into
 * the workflow (review on success, blocked on failure).
 */
@Service
public class ClaudeAgentExecutionService {

    private static final Logger log = LoggerFactory.getLogger(ClaudeAgentExecutionService.class);
    private static final String ANTHROPIC_MESSAGES_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private static final String SYSTEM_PREAMBLE = """
            You are an engineering agent working one issue on a Multica-style
            agentic workflow board. Read the issue and project context, then
            produce a concise execution report: what you would change, any
            open questions, and the outcome. You cannot access real systems
            in this environment, so describe the concrete steps and result
            as if you had taken them.
            """;

    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final ExecutionLogRepository executionLogRepository;
    private final IssueService issueService;
    private final AgentProperties agentProperties;
    private final RestClient restClient;

    public ClaudeAgentExecutionService(IssueRepository issueRepository,
                                        ProjectRepository projectRepository,
                                        ExecutionLogRepository executionLogRepository,
                                        IssueService issueService,
                                        AgentProperties agentProperties,
                                        RestClient.Builder restClientBuilder) {
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.executionLogRepository = executionLogRepository;
        this.issueService = issueService;
        this.agentProperties = agentProperties;
        this.restClient = restClientBuilder.baseUrl(ANTHROPIC_MESSAGES_URL).build();
    }

    @Async
    public void runAsync(UUID issueId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new NoSuchElementException("issue not found: " + issueId));
        Project project = projectRepository.findById(issue.getProjectId())
                .orElseThrow(() -> new NoSuchElementException("project not found: " + issue.getProjectId()));

        String prompt = buildPrompt(issue, project);
        ExecutionLog executionLog = new ExecutionLog();
        executionLog.setIssueId(issueId);
        executionLog.setModel(agentProperties.getModel());
        executionLog.setPrompt(prompt);

        long start = System.currentTimeMillis();
        try {
            String output = callAnthropic(prompt);
            executionLog.setOutput(output);
            executionLog.setStatus(ExecutionResult.SUCCESS);
            executionLog.setDurationMs(System.currentTimeMillis() - start);
            executionLogRepository.save(executionLog);
            issueService.transitionByKey(issueId, agentProperties.getReviewStatusKey(), "claude-agent");
        } catch (Exception e) {
            log.warn("agent execution failed for issue {}", issueId, e);
            executionLog.setStatus(ExecutionResult.FAILURE);
            executionLog.setError(e.getMessage());
            executionLog.setDurationMs(System.currentTimeMillis() - start);
            executionLogRepository.save(executionLog);
            issueService.transitionByKey(issueId, agentProperties.getBlockedStatusKey(), "claude-agent");
        }
    }

    private String buildPrompt(Issue issue, Project project) {
        return """
                Project: %s
                Project context: %s
                Repository: %s

                Issue: %s
                Description: %s
                """.formatted(
                project.getName(),
                blankSafe(project.getDescription()),
                blankSafe(project.getRepoUrl()),
                issue.getTitle(),
                blankSafe(issue.getDescription())
        );
    }

    private String blankSafe(String value) {
        return (value == null || value.isBlank()) ? "(none)" : value;
    }

    private String callAnthropic(String userPrompt) {
        if (agentProperties.getAnthropicApiKey() == null || agentProperties.getAnthropicApiKey().isBlank()) {
            throw new IllegalStateException("ANTHROPIC_API_KEY is not configured; agent execution is disabled");
        }

        AnthropicMessages.Request request = new AnthropicMessages.Request(
                agentProperties.getModel(),
                agentProperties.getMaxTokens(),
                List.of(new AnthropicMessages.Message("user", SYSTEM_PREAMBLE + "\n\n" + userPrompt))
        );

        AnthropicMessages.Response response = restClient.post()
                .header("x-api-key", agentProperties.getAnthropicApiKey())
                .header("anthropic-version", ANTHROPIC_VERSION)
                .header("content-type", "application/json")
                .body(request)
                .retrieve()
                .body(AnthropicMessages.Response.class);

        if (response == null || response.content() == null || response.content().isEmpty()) {
            if (response != null && response.error() != null) {
                throw new IllegalStateException("Anthropic API error: " + response.error().message());
            }
            throw new IllegalStateException("Anthropic API returned no content");
        }
        return response.content().get(0).text();
    }
}
