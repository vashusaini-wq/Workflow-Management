package ai.workflowmanagement.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "issue")
public class Issue {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(name = "workflow_id", nullable = false)
    private UUID workflowId;

    @Column(name = "status_id", nullable = false)
    private UUID statusId;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "assignee_type", nullable = false, length = 20)
    private AssigneeType assigneeType;

    @Column(name = "assignee_name", length = 200)
    private String assigneeName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "external_github_url", length = 500)
    private String externalGithubUrl;

    @Column(name = "external_jira_key", length = 50)
    private String externalJiraKey;

    @Column(name = "external_confluence_page_id", length = 100)
    private String externalConfluencePageId;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public void setProjectId(UUID projectId) {
        this.projectId = projectId;
    }

    public UUID getWorkflowId() {
        return workflowId;
    }

    public void setWorkflowId(UUID workflowId) {
        this.workflowId = workflowId;
    }

    public UUID getStatusId() {
        return statusId;
    }

    public void setStatusId(UUID statusId) {
        this.statusId = statusId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public AssigneeType getAssigneeType() {
        return assigneeType;
    }

    public void setAssigneeType(AssigneeType assigneeType) {
        this.assigneeType = assigneeType;
    }

    public String getAssigneeName() {
        return assigneeName;
    }

    public void setAssigneeName(String assigneeName) {
        this.assigneeName = assigneeName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getExternalGithubUrl() {
        return externalGithubUrl;
    }

    public void setExternalGithubUrl(String externalGithubUrl) {
        this.externalGithubUrl = externalGithubUrl;
    }

    public String getExternalJiraKey() {
        return externalJiraKey;
    }

    public void setExternalJiraKey(String externalJiraKey) {
        this.externalJiraKey = externalJiraKey;
    }

    public String getExternalConfluencePageId() {
        return externalConfluencePageId;
    }

    public void setExternalConfluencePageId(String externalConfluencePageId) {
        this.externalConfluencePageId = externalConfluencePageId;
    }
}
