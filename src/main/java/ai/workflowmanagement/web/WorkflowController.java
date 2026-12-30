package ai.workflowmanagement.web;

import ai.workflowmanagement.dto.WorkflowDtos;
import ai.workflowmanagement.service.WorkflowService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowService workflowService;

    public WorkflowController(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @GetMapping
    public List<WorkflowDtos.Response> list(@RequestParam(required = false) UUID projectId) {
        return workflowService.list(projectId).stream().map(WorkflowDtos.Response::from).toList();
    }

    @GetMapping("/{id}")
    public WorkflowDtos.Response get(@PathVariable UUID id) {
        return WorkflowDtos.Response.from(workflowService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkflowDtos.Response create(@Valid @RequestBody WorkflowDtos.CreateRequest request) {
        return WorkflowDtos.Response.from(workflowService.create(request.projectId(), request.name()));
    }

    @GetMapping("/{id}/steps")
    public List<WorkflowDtos.StepResponse> steps(@PathVariable UUID id) {
        return workflowService.steps(id).stream().map(WorkflowDtos.StepResponse::from).toList();
    }

    @PostMapping("/{id}/steps")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkflowDtos.StepResponse addStep(@PathVariable UUID id, @Valid @RequestBody WorkflowDtos.AddStepRequest request) {
        return WorkflowDtos.StepResponse.from(
                workflowService.addStep(id, request.statusId(), request.position(), request.rejectionTargetStatusId()));
    }
}
