package ai.workflowmanagement.service;

import ai.workflowmanagement.config.GithubProperties;
import ai.workflowmanagement.domain.AssigneeType;
import ai.workflowmanagement.domain.Issue;
import ai.workflowmanagement.domain.IssueStatus;
import ai.workflowmanagement.domain.Project;
import ai.workflowmanagement.domain.Workflow;
import ai.workflowmanagement.repository.IssueRepository;
import ai.workflowmanagement.repository.IssueStatusRepository;
import ai.workflowmanagement.repository.ProjectRepository;
import ai.workflowmanagement.repository.WorkflowRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GitHub is Multica's "native" integration in the design doc this app
 * follows: here that means real REST calls against api.github.com, not a
 * generic connected-app shim. Outbound push creates/updates a GitHub issue
 * mirroring the board issue; inbound webhook intake does the reverse for
 * newly opened GitHub issues.
 */
@Service
public class GithubIntegrationService {

    private static final Pattern REPO_PATTERN = Pattern.compile("github\\.com[/:]([^/]+)/([^/.]+)(?:\\.git)?/?$");

    private final GithubProperties properties;
    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final WorkflowRepository workflowRepository;
    private final IssueStatusRepository issueStatusRepository;
    private final IssueService issueService;
    private final RestClient restClient = RestClient.builder().baseUrl("https://api.github.com").build();

    public GithubIntegrationService(GithubProperties properties, IssueRepository issueRepository,
                                     ProjectRepository projectRepository, WorkflowRepository workflowRepository,
                                     IssueStatusRepository issueStatusRepository, IssueService issueService) {
        this.properties = properties;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.workflowRepository = workflowRepository;
        this.issueStatusRepository = issueStatusRepository;
        this.issueService = issueService;
    }

    public record RepoRef(String owner, String name) {
        public String fullName() {
            return owner + "/" + name;
        }
    }

    public static RepoRef parseRepo(String repoUrl) {
        if (repoUrl == null) {
            return null;
        }
        Matcher m = REPO_PATTERN.matcher(repoUrl);
        return m.find() ? new RepoRef(m.group(1), m.group(2)) : null;
    }

    @Transactional
    public IntegrationSyncResult push(UUID issueId) {
        if (!properties.isConfigured()) {
            return IntegrationSyncResult.disabled("GITHUB_TOKEN is not configured");
        }
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new NoSuchElementException("issue not found: " + issueId));
        Project project = projectRepository.findById(issue.getProjectId())
                .orElseThrow(() -> new NoSuchElementException("project not found: " + issue.getProjectId()));
        RepoRef repo = parseRepo(project.getRepoUrl());
        if (repo == null) {
            return IntegrationSyncResult.disabled("project has no GitHub repoUrl configured");
        }

        Map<String, Object> body = Map.of("title", issue.getTitle(), "body", bodyFor(issue));

        Map<?, ?> response;
        if (issue.getExternalGithubUrl() == null) {
            response = restClient.post()
                    .uri("/repos/{owner}/{repo}/issues", repo.owner(), repo.name())
                    .headers(this::authHeaders)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
        } else {
            long number = issueNumberFrom(issue.getExternalGithubUrl());
            response = restClient.patch()
                    .uri("/repos/{owner}/{repo}/issues/{number}", repo.owner(), repo.name(), number)
                    .headers(this::authHeaders)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
        }

        String htmlUrl = response != null ? String.valueOf(response.get("html_url")) : null;
        issue.setExternalGithubUrl(htmlUrl);
        issueRepository.save(issue);
        return IntegrationSyncResult.ok(htmlUrl);
    }

    /** Inbound: a GitHub "issues" webhook with action "opened" mirrors onto the board. */
    @Transactional
    public Issue handleIssueOpened(String repoFullName, String title, String body, String htmlUrl) {
        boolean alreadyMirrored = issueRepository.findAll().stream()
                .anyMatch(i -> htmlUrl.equals(i.getExternalGithubUrl()));
        if (alreadyMirrored) {
            return null;
        }

        UUID projectId = resolveProjectId(repoFullName);
        UUID workflowId = resolveWorkflowId(projectId);
        UUID intakeStatusId = intakeStatusId(workflowId);

        Issue created = issueService.create(projectId, workflowId, intakeStatusId,
                title, body, AssigneeType.MEMBER, "github-intake");
        created.setExternalGithubUrl(htmlUrl);
        return issueRepository.save(created);
    }

    private UUID resolveProjectId(String repoFullName) {
        List<Project> matches = projectRepository.findAll().stream()
                .filter(p -> {
                    RepoRef r = parseRepo(p.getRepoUrl());
                    return r != null && r.fullName().equalsIgnoreCase(repoFullName);
                })
                .toList();
        if (!matches.isEmpty()) {
            return matches.get(0).getId();
        }
        if (!properties.getDefaultProjectId().isBlank()) {
            return UUID.fromString(properties.getDefaultProjectId());
        }
        throw new IllegalArgumentException("no project's repoUrl matches " + repoFullName
                + " and workflow-management.integrations.github.default-project-id is not configured");
    }

    private UUID resolveWorkflowId(UUID projectId) {
        List<Workflow> projectWorkflows = workflowRepository.findByProjectId(projectId);
        if (!projectWorkflows.isEmpty()) {
            return projectWorkflows.get(0).getId();
        }
        if (!properties.getDefaultWorkflowId().isBlank()) {
            return UUID.fromString(properties.getDefaultWorkflowId());
        }
        throw new IllegalArgumentException("project " + projectId + " has no workflow and "
                + "workflow-management.integrations.github.default-workflow-id is not configured");
    }

    private UUID intakeStatusId(UUID workflowId) {
        IssueStatus intakeStatus = issueStatusRepository.findByKey(properties.getIntakeStatusKey())
                .orElseThrow(() -> new IllegalStateException("status not found: " + properties.getIntakeStatusKey()));
        boolean isStepOfWorkflow = issueService.steps(workflowId).stream()
                .anyMatch(s -> s.getStatusId().equals(intakeStatus.getId()));
        if (!isStepOfWorkflow) {
            throw new IllegalStateException(
                    "intake status '" + properties.getIntakeStatusKey() + "' is not a step of workflow " + workflowId);
        }
        return intakeStatus.getId();
    }

    private String bodyFor(Issue issue) {
        return (issue.getDescription() == null ? "" : issue.getDescription())
                + "\n\n---\nMirrored from Workflow Management issue " + issue.getId();
    }

    private long issueNumberFrom(String htmlUrl) {
        String[] parts = htmlUrl.split("/");
        return Long.parseLong(parts[parts.length - 1]);
    }

    private void authHeaders(HttpHeaders headers) {
        headers.set("Authorization", "Bearer " + properties.getToken());
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
    }
}
