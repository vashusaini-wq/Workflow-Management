package ai.workflowmanagement.dto;

import ai.workflowmanagement.domain.Workflow;
import ai.workflowmanagement.domain.WorkflowStep;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public final class WorkflowDtos {

    private WorkflowDtos() {
    }

    public record CreateRequest(@NotNull UUID projectId, @NotBlank String name) {
    }

    public record AddStepRequest(@NotNull UUID statusId, int position, UUID rejectionTargetStatusId) {
    }

    public record Response(UUID id, UUID projectId, String name) {
        public static Response from(Workflow w) {
            return new Response(w.getId(), w.getProjectId(), w.getName());
        }
    }

    public record StepResponse(UUID id, UUID statusId, int position, UUID rejectionTargetStatusId) {
        public static StepResponse from(WorkflowStep s) {
            return new StepResponse(s.getId(), s.getStatusId(), s.getPosition(), s.getRejectionTargetStatusId());
        }
    }
}
