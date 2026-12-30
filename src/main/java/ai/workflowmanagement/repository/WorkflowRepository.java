package ai.workflowmanagement.repository;

import ai.workflowmanagement.domain.Workflow;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface WorkflowRepository extends JpaRepository<Workflow, UUID> {
    List<Workflow> findByProjectId(UUID projectId);
}
