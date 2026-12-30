package ai.workflowmanagement.dto;

import ai.workflowmanagement.domain.AssigneeType;
import ai.workflowmanagement.domain.Issue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public final class IssueDtos {

    private IssueDtos() {
    }

    public record CreateRequest(@NotNull UUID projectId, @NotNull UUID workflowId, @NotNull UUID initialStatusId,
                                 @NotBlank String title, String description,
                                 @NotNull AssigneeType assigneeType, String assigneeName) {
    }

    public record TransitionRequest(@NotNull UUID targetStatusId, String changedBy) {
    }

    public record Response(UUID id, UUID projectId, UUID workflowId, UUID statusId, String title, String description,
                            AssigneeType assigneeType, String assigneeName, Instant createdAt, Instant updatedAt) {
        public static Response from(Issue i) {
            return new Response(i.getId(), i.getProjectId(), i.getWorkflowId(), i.getStatusId(), i.getTitle(),
                    i.getDescription(), i.getAssigneeType(), i.getAssigneeName(), i.getCreatedAt(), i.getUpdatedAt());
        }
    }
}
