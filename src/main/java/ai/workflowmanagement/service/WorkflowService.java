package ai.workflowmanagement.service;

import ai.workflowmanagement.domain.Workflow;
import ai.workflowmanagement.domain.WorkflowStep;
import ai.workflowmanagement.repository.WorkflowRepository;
import ai.workflowmanagement.repository.WorkflowStepRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final WorkflowStepRepository workflowStepRepository;

    public WorkflowService(WorkflowRepository workflowRepository, WorkflowStepRepository workflowStepRepository) {
        this.workflowRepository = workflowRepository;
        this.workflowStepRepository = workflowStepRepository;
    }

    public List<Workflow> list(UUID projectId) {
        return projectId == null ? workflowRepository.findAll() : workflowRepository.findByProjectId(projectId);
    }

    public Workflow get(UUID id) {
        return workflowRepository.findById(id).orElseThrow(() -> new NoSuchElementException("workflow not found: " + id));
    }

    public Workflow create(UUID projectId, String name) {
        Workflow workflow = new Workflow();
        workflow.setProjectId(projectId);
        workflow.setName(name);
        return workflowRepository.save(workflow);
    }

    public List<WorkflowStep> steps(UUID workflowId) {
        return workflowStepRepository.findByWorkflowIdOrderByPosition(workflowId);
    }

    @Transactional
    public WorkflowStep addStep(UUID workflowId, UUID statusId, int position, UUID rejectionTargetStatusId) {
        WorkflowStep step = new WorkflowStep();
        step.setWorkflowId(workflowId);
        step.setStatusId(statusId);
        step.setPosition(position);
        step.setRejectionTargetStatusId(rejectionTargetStatusId);
        return workflowStepRepository.save(step);
    }
}
