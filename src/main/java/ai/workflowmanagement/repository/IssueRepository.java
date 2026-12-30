package ai.workflowmanagement.repository;

import ai.workflowmanagement.domain.Issue;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IssueRepository extends JpaRepository<Issue, UUID> {
    List<Issue> findByProjectId(UUID projectId);

    Optional<Issue> findByExternalJiraKey(String externalJiraKey);
}
