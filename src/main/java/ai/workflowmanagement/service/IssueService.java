package ai.workflowmanagement.service;

import ai.workflowmanagement.domain.AssigneeType;
import ai.workflowmanagement.domain.Issue;
import ai.workflowmanagement.domain.IssueStatus;
import ai.workflowmanagement.domain.IssueStatusHistory;
import ai.workflowmanagement.domain.WorkflowStep;
import ai.workflowmanagement.repository.IssueRepository;
import ai.workflowmanagement.repository.IssueStatusHistoryRepository;
import ai.workflowmanagement.repository.IssueStatusRepository;
import ai.workflowmanagement.repository.WorkflowStepRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;

@Service
public class IssueService {

    /**
     * Statuses whose entry hands a freshly-assigned agent a live run. Kept as
     * an explicit allowlist (not "any non-parking status") so routing an
     * issue into In Review or Blocked after a run never re-triggers one.
     */
    private static final Set<String> AUTO_START_STATUS_KEYS = Set.of("todo", "in_progress");

    private final IssueRepository issueRepository;
    private final IssueStatusRepository issueStatusRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final IssueStatusHistoryRepository issueStatusHistoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    public IssueService(IssueRepository issueRepository,
                         IssueStatusRepository issueStatusRepository,
                         WorkflowStepRepository workflowStepRepository,
                         IssueStatusHistoryRepository issueStatusHistoryRepository,
                         ApplicationEventPublisher eventPublisher) {
        this.issueRepository = issueRepository;
        this.issueStatusRepository = issueStatusRepository;
        this.workflowStepRepository = workflowStepRepository;
        this.issueStatusHistoryRepository = issueStatusHistoryRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<Issue> list(UUID projectId) {
        return projectId == null ? issueRepository.findAll() : issueRepository.findByProjectId(projectId);
    }

    public Issue get(UUID id) {
        return issueRepository.findById(id).orElseThrow(() -> new NoSuchElementException("issue not found: " + id));
    }

    @Transactional
    public Issue create(UUID projectId, UUID workflowId, UUID initialStatusId, String title, String description,
                         AssigneeType assigneeType, String assigneeName) {
        requireStepInWorkflow(workflowId, initialStatusId);

        Issue issue = new Issue();
        issue.setProjectId(projectId);
        issue.setWorkflowId(workflowId);
        issue.setStatusId(initialStatusId);
        issue.setTitle(title);
        issue.setDescription(description);
        issue.setAssigneeType(assigneeType);
        issue.setAssigneeName(assigneeName);
        issue = issueRepository.save(issue);

        issueStatusHistoryRepository.save(new IssueStatusHistory(issue.getId(), null, initialStatusId, "system"));
        maybeTriggerAgent(issue);
        return issue;
    }

    @Transactional
    public Issue transition(UUID issueId, UUID targetStatusId, String changedBy) {
        Issue issue = get(issueId);
        requireStepInWorkflow(issue.getWorkflowId(), targetStatusId);

        UUID previousStatusId = issue.getStatusId();
        issue.setStatusId(targetStatusId);
        issue = issueRepository.save(issue);
        issueStatusHistoryRepository.save(new IssueStatusHistory(issueId, previousStatusId, targetStatusId, changedBy));

        maybeTriggerAgent(issue);
        return issue;
    }

    @Transactional
    public Issue transitionByKey(UUID issueId, String statusKey, String changedBy) {
        IssueStatus status = issueStatusRepository.findByKey(statusKey)
                .orElseThrow(() -> new NoSuchElementException("status not found: " + statusKey));
        return transition(issueId, status.getId(), changedBy);
    }

    private void requireStepInWorkflow(UUID workflowId, UUID statusId) {
        workflowStepRepository.findByWorkflowIdAndStatusId(workflowId, statusId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "status " + statusId + " is not a step of workflow " + workflowId));
    }

    private void maybeTriggerAgent(Issue issue) {
        if (issue.getAssigneeType() != AssigneeType.AGENT) {
            return;
        }
        IssueStatus status = issueStatusRepository.findById(issue.getStatusId())
                .orElseThrow(() -> new NoSuchElementException("status not found: " + issue.getStatusId()));
        if (status.isParksAgent() || !AUTO_START_STATUS_KEYS.contains(status.getKey())) {
            return;
        }
        // Published, not called directly: the listener only fires once this
        // transaction commits, so the async execution thread's own DB
        // connection can actually see the issue row (see AgentRunEventListener).
        eventPublisher.publishEvent(new AgentRunRequestedEvent(issue.getId()));
    }

    public List<WorkflowStep> steps(UUID workflowId) {
        return workflowStepRepository.findByWorkflowIdOrderByPosition(workflowId);
    }
}
