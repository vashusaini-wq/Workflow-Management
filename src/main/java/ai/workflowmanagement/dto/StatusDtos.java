package ai.workflowmanagement.dto;

import ai.workflowmanagement.domain.IssueStatus;
import ai.workflowmanagement.domain.StatusCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public final class StatusDtos {

    private StatusDtos() {
    }

    public record CreateRequest(@NotBlank String key, @NotBlank String name, @NotNull StatusCategory category,
                                 boolean parksAgent) {
    }

    public record Response(UUID id, String key, String name, StatusCategory category, boolean parksAgent,
                            boolean system) {
        public static Response from(IssueStatus s) {
            return new Response(s.getId(), s.getKey(), s.getName(), s.getCategory(), s.isParksAgent(), s.isSystem());
        }
    }
}
