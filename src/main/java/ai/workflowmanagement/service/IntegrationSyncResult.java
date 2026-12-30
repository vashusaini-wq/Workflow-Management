package ai.workflowmanagement.service;

/** Uniform outcome for an outbound push to GitHub, Jira, or Confluence. */
public record IntegrationSyncResult(String status, String detail) {

    public static IntegrationSyncResult ok(String detail) {
        return new IntegrationSyncResult("ok", detail);
    }

    public static IntegrationSyncResult disabled(String reason) {
        return new IntegrationSyncResult("disabled", reason);
    }
}
