package ai.workflowmanagement.repository;

import ai.workflowmanagement.domain.IssueStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface IssueStatusRepository extends JpaRepository<IssueStatus, UUID> {
    Optional<IssueStatus> findByKey(String key);
}
