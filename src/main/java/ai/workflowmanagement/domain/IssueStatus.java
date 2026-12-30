package ai.workflowmanagement.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * The status library: a workspace-wide catalog of statuses, each with a
 * lifecycle category and a "parks agent" flag. parksAgent = true means
 * assigning an AGENT while an issue sits in this status does not auto-start
 * a run (e.g. Backlog, or a custom "Needs Decision" status).
 */
@Entity
@Table(name = "issue_status")
public class IssueStatus {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String key;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusCategory category;

    @Column(name = "parks_agent", nullable = false)
    private boolean parksAgent;

    @Column(name = "is_system", nullable = false)
    private boolean system;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public StatusCategory getCategory() {
        return category;
    }

    public void setCategory(StatusCategory category) {
        this.category = category;
    }

    public boolean isParksAgent() {
        return parksAgent;
    }

    public void setParksAgent(boolean parksAgent) {
        this.parksAgent = parksAgent;
    }

    public boolean isSystem() {
        return system;
    }

    public void setSystem(boolean system) {
        this.system = system;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
