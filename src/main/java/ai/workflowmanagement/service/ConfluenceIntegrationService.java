package ai.workflowmanagement.service;

import ai.workflowmanagement.config.ConfluenceProperties;
import ai.workflowmanagement.domain.ExecutionLog;
import ai.workflowmanagement.domain.Issue;
import ai.workflowmanagement.repository.ExecutionLogRepository;
import ai.workflowmanagement.repository.IssueRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Confluence, like Jira, is a connected app here: an agent or a human
 * decides when an issue's state is worth writing to a page, rather than
 * every transition silently fanning out to Confluence.
 */
@Service
public class ConfluenceIntegrationService {

    private final ConfluenceProperties properties;
    private final IssueRepository issueRepository;
    private final ExecutionLogRepository executionLogRepository;

    public ConfluenceIntegrationService(ConfluenceProperties properties, IssueRepository issueRepository,
                                         ExecutionLogRepository executionLogRepository) {
        this.properties = properties;
        this.issueRepository = issueRepository;
        this.executionLogRepository = executionLogRepository;
    }

    @Transactional
    public IntegrationSyncResult appendIssueSummary(UUID issueId) {
        if (!properties.isConfigured()) {
            return IntegrationSyncResult.disabled("Confluence base URL/email/API token are not fully configured");
        }
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new NoSuchElementException("issue not found: " + issueId));

        String pageId = issue.getExternalConfluencePageId() != null
                ? issue.getExternalConfluencePageId()
                : properties.getDefaultPageId();
        if (pageId.isBlank()) {
            return IntegrationSyncResult.disabled("issue has no Confluence page id and no default-page-id is configured");
        }

        String summary = latestSummary(issue);
        Map<String, Object> payload = Map.of(
                "type", "comment",
                "container", Map.of("id", pageId, "type", "page"),
                "body", Map.of("storage", Map.of(
                        "value", "<p><strong>" + escapeHtml(issue.getTitle()) + "</strong></p><p>" + escapeHtml(summary) + "</p>",
                        "representation", "storage"
                ))
        );

        client().post()
                .uri("/wiki/rest/api/content/{pageId}/child/comment", pageId)
                .body(payload)
                .retrieve()
                .toBodilessEntity();

        if (issue.getExternalConfluencePageId() == null) {
            issue.setExternalConfluencePageId(pageId);
            issueRepository.save(issue);
        }
        return IntegrationSyncResult.ok("commented on page " + pageId);
    }

    private String latestSummary(Issue issue) {
        List<ExecutionLog> runs = executionLogRepository.findByIssueIdOrderByCreatedAtDesc(issue.getId());
        if (!runs.isEmpty()) {
            ExecutionLog latest = runs.get(0);
            return latest.getStatus() + ": " + (latest.getOutput() != null ? latest.getOutput() : latest.getError());
        }
        return issue.getDescription() != null ? issue.getDescription() : "(no description)";
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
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
}
