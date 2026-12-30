package ai.workflowmanagement.web;

import ai.workflowmanagement.config.GithubProperties;
import ai.workflowmanagement.domain.Issue;
import ai.workflowmanagement.service.GithubIntegrationService;
import ai.workflowmanagement.service.JiraIntegrationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

/**
 * Inbound half of the GitHub/Jira connectors: a webhook from either tool
 * mirrors a newly opened ticket onto the board (Triage-style intake), the
 * same shape as an Autopilot's "create issue" trigger in the design doc.
 */
@RestController
@RequestMapping("/api/integrations")
public class IntegrationWebhookController {

    private final GithubIntegrationService githubIntegrationService;
    private final JiraIntegrationService jiraIntegrationService;
    private final GithubProperties githubProperties;
    private final ObjectMapper objectMapper;

    public IntegrationWebhookController(GithubIntegrationService githubIntegrationService,
                                         JiraIntegrationService jiraIntegrationService,
                                         GithubProperties githubProperties,
                                         ObjectMapper objectMapper) {
        this.githubIntegrationService = githubIntegrationService;
        this.jiraIntegrationService = jiraIntegrationService;
        this.githubProperties = githubProperties;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/github/webhook")
    public ResponseEntity<Map<String, Object>> githubWebhook(
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
            @RequestHeader(value = "X-GitHub-Event", required = false) String eventType,
            @RequestBody String rawBody) {

        if (!githubProperties.getWebhookSecret().isBlank() && !signatureValid(rawBody, signature)) {
            return ResponseEntity.status(401).body(Map.of("error", "invalid webhook signature"));
        }
        if (!"issues".equals(eventType)) {
            return ResponseEntity.ok(Map.of("status", "ignored", "reason", "not an issues event"));
        }

        Map<?, ?> payload = parseJson(rawBody);
        if (!"opened".equals(payload.get("action"))) {
            return ResponseEntity.ok(Map.of("status", "ignored", "reason", "not an opened action"));
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> issuePayload = (Map<String, Object>) payload.get("issue");
        @SuppressWarnings("unchecked")
        Map<String, Object> repoPayload = (Map<String, Object>) payload.get("repository");
        Issue created = githubIntegrationService.handleIssueOpened(
                String.valueOf(repoPayload.get("full_name")),
                String.valueOf(issuePayload.get("title")),
                String.valueOf(issuePayload.getOrDefault("body", "")),
                String.valueOf(issuePayload.get("html_url")));

        return ResponseEntity.ok(created == null
                ? Map.of("status", "already-mirrored")
                : Map.of("status", "created", "issueId", created.getId()));
    }

    @PostMapping("/jira/webhook")
    public ResponseEntity<Map<String, Object>> jiraWebhook(@RequestBody String rawBody) {
        Map<?, ?> payload = parseJson(rawBody);
        String webhookEvent = String.valueOf(payload.get("webhookEvent"));
        if (!"jira:issue_created".equals(webhookEvent)) {
            return ResponseEntity.ok(Map.of("status", "ignored", "reason", "not jira:issue_created"));
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> issuePayload = (Map<String, Object>) payload.get("issue");
        @SuppressWarnings("unchecked")
        Map<String, Object> fields = (Map<String, Object>) issuePayload.get("fields");
        Issue created = jiraIntegrationService.handleIssueCreated(
                String.valueOf(issuePayload.get("key")),
                String.valueOf(fields.get("summary")),
                String.valueOf(fields.getOrDefault("description", "")));

        return ResponseEntity.ok(created == null
                ? Map.of("status", "already-mirrored")
                : Map.of("status", "created", "issueId", created.getId()));
    }

    private boolean signatureValid(String rawBody, String signatureHeader) {
        if (signatureHeader == null || !signatureHeader.startsWith("sha256=")) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(githubProperties.getWebhookSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] computed = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            String expected = "sha256=" + HexFormat.of().formatHex(computed);
            return expected.equals(signatureHeader);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            return false;
        }
    }

    private Map<?, ?> parseJson(String rawBody) {
        try {
            return objectMapper.readValue(rawBody, Map.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("invalid JSON payload: " + e.getMessage());
        }
    }
}
