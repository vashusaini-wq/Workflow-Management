package ai.workflowmanagement.domain;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * One column of a Workflow's board: a status at a given position, with an
 * optional rejection target (e.g. In Review, rejected, goes back to In Progress).
 */
@Entity
@Table(name = "workflow_step")
public class WorkflowStep {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "workflow_id", nullable = false)
    private UUID workflowId;

    @Column(name = "status_id", nullable = false)
    private UUID statusId;

    @Column(nullable = false)
    private int position;

    @Column(name = "rejection_target_status_id")
    private UUID rejectionTargetStatusId;

    public UUID getId() {
        return id;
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

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public UUID getRejectionTargetStatusId() {
        return rejectionTargetStatusId;
    }

    public void setRejectionTargetStatusId(UUID rejectionTargetStatusId) {
        this.rejectionTargetStatusId = rejectionTargetStatusId;
    }
}
