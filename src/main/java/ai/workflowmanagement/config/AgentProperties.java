package ai.workflowmanagement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "workflow-management.agent")
public class AgentProperties {

    /** Anthropic API key. Blank disables agent execution (issues just sit assigned). */
    private String anthropicApiKey = "";

    private String model = "claude-sonnet-4-5";

    private int maxTokens = 2048;

    private String reviewStatusKey = "in_review";

    private String blockedStatusKey = "blocked";

    public String getAnthropicApiKey() {
        return anthropicApiKey;
    }

    public void setAnthropicApiKey(String anthropicApiKey) {
        this.anthropicApiKey = anthropicApiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    public String getReviewStatusKey() {
        return reviewStatusKey;
    }

    public void setReviewStatusKey(String reviewStatusKey) {
        this.reviewStatusKey = reviewStatusKey;
    }

    public String getBlockedStatusKey() {
        return blockedStatusKey;
    }

    public void setBlockedStatusKey(String blockedStatusKey) {
        this.blockedStatusKey = blockedStatusKey;
    }
}
