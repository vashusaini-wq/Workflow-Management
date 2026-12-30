package ai.workflowmanagement.repository;

import ai.workflowmanagement.domain.IssueStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface IssueStatusHistoryRepository extends JpaRepository<IssueStatusHistory, UUID> {
    List<IssueStatusHistory> findByIssueIdOrderByCreatedAtAsc(UUID issueId);
}
