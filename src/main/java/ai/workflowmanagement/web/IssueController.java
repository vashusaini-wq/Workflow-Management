package ai.workflowmanagement.web;

import ai.workflowmanagement.dto.ExecutionLogDtos;
import ai.workflowmanagement.dto.IssueDtos;
import ai.workflowmanagement.repository.ExecutionLogRepository;
import ai.workflowmanagement.service.ConfluenceIntegrationService;
import ai.workflowmanagement.service.GithubIntegrationService;
import ai.workflowmanagement.service.IntegrationSyncResult;
import ai.workflowmanagement.service.IssueService;
import ai.workflowmanagement.service.JiraIntegrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/issues")
public class IssueController {

    private final IssueService issueService;
    private final ExecutionLogRepository executionLogRepository;
    private final GithubIntegrationService githubIntegrationService;
    private final JiraIntegrationService jiraIntegrationService;
    private final ConfluenceIntegrationService confluenceIntegrationService;

    public IssueController(IssueService issueService, ExecutionLogRepository executionLogRepository,
                            GithubIntegrationService githubIntegrationService,
                            JiraIntegrationService jiraIntegrationService,
                            ConfluenceIntegrationService confluenceIntegrationService) {
        this.issueService = issueService;
        this.executionLogRepository = executionLogRepository;
        this.githubIntegrationService = githubIntegrationService;
        this.jiraIntegrationService = jiraIntegrationService;
        this.confluenceIntegrationService = confluenceIntegrationService;
    }

    @GetMapping
    public List<IssueDtos.Response> list(@RequestParam(required = false) UUID projectId) {
        return issueService.list(projectId).stream().map(IssueDtos.Response::from).toList();
    }

    @GetMapping("/{id}")
    public IssueDtos.Response get(@PathVariable UUID id) {
        return IssueDtos.Response.from(issueService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueDtos.Response create(@Valid @RequestBody IssueDtos.CreateRequest request) {
        return IssueDtos.Response.from(issueService.create(
                request.projectId(), request.workflowId(), request.initialStatusId(),
                request.title(), request.description(), request.assigneeType(), request.assigneeName()));
    }

    @PostMapping("/{id}/transition")
    public IssueDtos.Response transition(@PathVariable UUID id, @Valid @RequestBody IssueDtos.TransitionRequest request) {
        String changedBy = (request.changedBy() == null || request.changedBy().isBlank()) ? "user" : request.changedBy();
        return IssueDtos.Response.from(issueService.transition(id, request.targetStatusId(), changedBy));
    }

    @GetMapping("/{id}/executions")
    public List<ExecutionLogDtos.Response> executions(@PathVariable UUID id) {
        return executionLogRepository.findByIssueIdOrderByCreatedAtDesc(id).stream()
                .map(ExecutionLogDtos.Response::from).toList();
    }

    @PostMapping("/{id}/sync/github")
    public IntegrationSyncResult syncGithub(@PathVariable UUID id) {
        return githubIntegrationService.push(id);
    }

    @PostMapping("/{id}/sync/jira")
    public IntegrationSyncResult syncJira(@PathVariable UUID id) {
        return jiraIntegrationService.push(id);
    }

    @PostMapping("/{id}/sync/confluence")
    public IntegrationSyncResult syncConfluence(@PathVariable UUID id) {
        return confluenceIntegrationService.appendIssueSummary(id);
    }
}
