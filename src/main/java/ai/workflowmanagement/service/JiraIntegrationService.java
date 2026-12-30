package ai.workflowmanagement.service;

import ai.workflowmanagement.config.JiraProperties;
import ai.workflowmanagement.domain.AssigneeType;
import ai.workflowmanagement.domain.Issue;
import ai.workflowmanagement.domain.IssueStatus;
import ai.workflowmanagement.repository.IssueRepository;
import ai.workflowmanagement.repository.IssueStatusRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Jira is a "connected app" in the design doc this app follows: real API
 * access scoped to one Jira project, not a bidirectional live sync. Outbound
 * push creates/updates a Jira ticket for a board issue; inbound webhook
 * intake mirrors a newly created Jira ticket onto the board. Keeping Jira in
 * step after that is a deliberate action (another push), not automatic.
 */
@Service
public class JiraIntegrationService {

    /** Statuses a redelivered/late "moved to To Do" webhook may still safely fast-forward from. */
    private static final Set<String> NOT_YET_STARTED_STATUS_KEYS = Set.of("backlog", "needs_decision");

    private final JiraProperties properties;
    private final IssueRepository issueRepository;
    private final IssueStatusRepository issueStatusRepository;
    private final IssueService issueService;

    public JiraIntegrationService(JiraProperties properties, IssueRepository issueRepository,
                                   IssueStatusRepository issueStatusRepository, IssueService issueService) {
        this.properties = properties;
        this.issueRepository = issueRepository;
        this.issueStatusRepository = issueStatusRepository;
        this.issueService = issueService;
    }

    @Transactional
    public IntegrationSyncResult push(UUID issueId) {
        if (!properties.isConfigured()) {
            return IntegrationSyncResult.disabled("Jira base URL/email/API token are not fully configured");
        }
        if (properties.getProjectKey().isBlank()) {
            return IntegrationSyncResult.disabled("workflow-management.integrations.jira.project-key is not configured");
        }
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new NoSuchElementException("issue not found: " + issueId));

        RestClient client = client();

        if (issue.getExternalJiraKey() == null) {
            Map<String, Object> payload = Map.of("fields", Map.of(
                    "project", Map.of("key", properties.getProjectKey()),
                    "summary", issue.getTitle(),
                    "description", adfParagraph(issue.getDescription()),
                    "issuetype", Map.of("name", "Task")
            ));
            Map<?, ?> response = client.post()
                    .uri("/rest/api/3/issue")
                    .body(payload)
                    .retrieve()
                    .body(Map.class);
            String key = response != null ? String.valueOf(response.get("key")) : null;
            issue.setExternalJiraKey(key);
            issueRepository.save(issue);
            return IntegrationSyncResult.ok(key);
        }

        Map<String, Object> payload = Map.of("fields", Map.of(
                "summary", issue.getTitle(),
                "description", adfParagraph(issue.getDescription())
        ));
        client.put()
                .uri("/rest/api/3/issue/{key}", issue.getExternalJiraKey())
                .body(payload)
                .retrieve()
                .toBodilessEntity();
        return IntegrationSyncResult.ok(issue.getExternalJiraKey());
    }

    /** Inbound: a Jira "jira:issue_created" webhook mirrors onto the board's configured intake project/workflow. */
    @Transactional
    public Issue handleIssueCreated(String jiraKey, String summary, String description) {
        if (issueRepository.findByExternalJiraKey(jiraKey).isPresent()) {
            return null;
        }
        if (properties.getDefaultProjectId().isBlank() || properties.getDefaultWorkflowId().isBlank()) {
            throw new IllegalStateException("workflow-management.integrations.jira.default-project-id/"
                    + "default-workflow-id must be configured for Jira webhook intake");
        }
        UUID projectId = UUID.fromString(properties.getDefaultProjectId());
        UUID workflowId = UUID.fromString(properties.getDefaultWorkflowId());

        IssueStatus intakeStatus = issueStatusRepository.findByKey(properties.getIntakeStatusKey())
                .orElseThrow(() -> new IllegalStateException("status not found: " + properties.getIntakeStatusKey()));

        Issue created = issueService.create(projectId, workflowId, intakeStatus.getId(),
                summary, description, AssigneeType.MEMBER, "jira-intake");
        created.setExternalJiraKey(jiraKey);
        return issueRepository.save(created);
    }

    /**
     * Inbound: a Jira "jira:issue_updated" webhook whose changelog shows the
     * status moving to the configured "To Do" name is the orchestrator's
     * pickup signal - Jira's own workflow is the trigger, not this app's
     * board. An issue already mirrored is handed to the agent by
     * transitioning it into {@code todo} (only from a not-yet-started
     * status, so a redelivered or later webhook can't restart a run already
     * in flight); an issue Jira never told us about yet is created directly
     * into {@code todo} with an agent assignee.
     */
    @Transactional
    public Issue handleStatusChangedToTodo(String jiraKey, String summary, String description) {
        IssueStatus todoStatus = issueStatusRepository.findByKey("todo")
                .orElseThrow(() -> new IllegalStateException("status not found: todo"));

        Optional<Issue> existing = issueRepository.findByExternalJiraKey(jiraKey);
        if (existing.isEmpty()) {
            return createDirectlyInTodo(jiraKey, summary, description, todoStatus);
        }

        Issue issue = existing.get();
        if (!NOT_YET_STARTED_STATUS_KEYS.contains(currentStatusKey(issue))) {
            return null;
        }
        issue.setAssigneeType(AssigneeType.AGENT);
        issue.setAssigneeName("claude-agent");
        issueRepository.save(issue);
        return issueService.transition(issue.getId(), todoStatus.getId(), "jira-webhook");
    }

    private Issue createDirectlyInTodo(String jiraKey, String summary, String description, IssueStatus todoStatus) {
        if (properties.getDefaultProjectId().isBlank() || properties.getDefaultWorkflowId().isBlank()) {
            throw new IllegalStateException("workflow-management.integrations.jira.default-project-id/"
                    + "default-workflow-id must be configured for Jira webhook intake");
        }
        UUID projectId = UUID.fromString(properties.getDefaultProjectId());
        UUID workflowId = UUID.fromString(properties.getDefaultWorkflowId());

        Issue created = issueService.create(projectId, workflowId, todoStatus.getId(),
                summary, description, AssigneeType.AGENT, "claude-agent");
        created.setExternalJiraKey(jiraKey);
        return issueRepository.save(created);
    }

    private String currentStatusKey(Issue issue) {
        return issueStatusRepository.findById(issue.getStatusId())
                .orElseThrow(() -> new NoSuchElementException("status not found: " + issue.getStatusId()))
                .getKey();
    }

    private RestClient client() {
        String credentials = Base64.getEncoder()
                .encodeToString((properties.getEmail() + ":" + properties.getApiToken()).getBytes(StandardCharsets.UTF_8));
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic " + credentials)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, "application/json")
                .build();
    }

    /** Minimal Atlassian Document Format wrapper - a single paragraph of plain text. */
    private Map<String, Object> adfParagraph(String text) {
        String safe = text == null ? "" : text;
        return Map.of(
                "type", "doc",
                "version", 1,
                "content", new Object[]{Map.of(
                        "type", "paragraph",
                        "content", new Object[]{Map.of("type", "text", "text", safe)}
                )}
        );
    }
}
