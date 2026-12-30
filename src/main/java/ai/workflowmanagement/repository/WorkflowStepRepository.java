package ai.workflowmanagement.repository;

import ai.workflowmanagement.domain.WorkflowStep;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowStepRepository extends JpaRepository<WorkflowStep, UUID> {
    List<WorkflowStep> findByWorkflowIdOrderByPosition(UUID workflowId);

    Optional<WorkflowStep> findByWorkflowIdAndStatusId(UUID workflowId, UUID statusId);
}
