package ai.workflowmanagement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "workflow-management.integrations.jira")
public class JiraProperties {

    /** e.g. https://your-domain.atlassian.net. Blank disables the connector. */
    private String baseUrl = "";

    private String email = "";

    private String apiToken = "";

    /** Jira project key new/synced tickets are created under, e.g. "WFM". */
    private String projectKey = "";

    /** Status key new board issues from a Jira webhook land in. */
    private String intakeStatusKey = "backlog";

    /** Board project/workflow Jira webhook intake files new issues under. */
    private String defaultProjectId = "";
    private String defaultWorkflowId = "";

    /**
     * The Jira status name (exact, as configured in the Jira workflow -
     * typically "To Do") that triggers Claude to pick the story up. Only a
     * transition INTO this status starts a run; issue creation alone does
     * not.
     */
    private String todoStatusName = "To Do";

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getApiToken() {
        return apiToken;
    }

    public void setApiToken(String apiToken) {
        this.apiToken = apiToken;
    }

    public String getProjectKey() {
        return projectKey;
    }

    public void setProjectKey(String projectKey) {
        this.projectKey = projectKey;
    }

    public String getIntakeStatusKey() {
        return intakeStatusKey;
    }

    public void setIntakeStatusKey(String intakeStatusKey) {
        this.intakeStatusKey = intakeStatusKey;
    }

    public boolean isConfigured() {
        return baseUrl != null && !baseUrl.isBlank()
                && email != null && !email.isBlank()
                && apiToken != null && !apiToken.isBlank();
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

    public String getTodoStatusName() {
        return todoStatusName;
    }

    public void setTodoStatusName(String todoStatusName) {
        this.todoStatusName = todoStatusName;
    }
}
