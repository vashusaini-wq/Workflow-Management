package ai.workflowmanagement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "workflow-management.integrations.github")
public class GithubProperties {

    /** Personal access token or GitHub App installation token. Blank disables the connector. */
    private String token = "";

    /** Shared secret used to verify inbound webhook signatures (X-Hub-Signature-256). Blank skips verification. */
    private String webhookSecret = "";

    /** Status key new board issues from a GitHub webhook land in. */
    private String intakeStatusKey = "backlog";

    /**
     * Fallback project/workflow for webhook intake when the payload's repo
     * doesn't match any project's repoUrl. Blank means "reject unmatched
     * repos" rather than guessing a board to file them on.
     */
    private String defaultProjectId = "";
    private String defaultWorkflowId = "";

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }

    public String getIntakeStatusKey() {
        return intakeStatusKey;
    }

    public void setIntakeStatusKey(String intakeStatusKey) {
        this.intakeStatusKey = intakeStatusKey;
    }

    public boolean isConfigured() {
        return token != null && !token.isBlank();
    }

    public String getDefaultProjectId() {
        return defaultProjectId;
    }

    public void setDefaultProjectId(String defaultProjectId) {
        this.defaultProjectId = defaultProjectId;
    }

    public String getDefaultWorkflowId() {
        return defaultWorkflowId;
    }

    public void setDefaultWorkflowId(String defaultWorkflowId) {
        this.defaultWorkflowId = defaultWorkflowId;
    }
}
