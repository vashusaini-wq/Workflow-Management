package ai.workflowmanagement.dto;

import ai.workflowmanagement.domain.Project;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record CreateRequest(@NotBlank String name, String description, String repoUrl) {
    }

    public record Response(UUID id, String name, String description, String repoUrl, Instant createdAt) {
        public static Response from(Project p) {
            return new Response(p.getId(), p.getName(), p.getDescription(), p.getRepoUrl(), p.getCreatedAt());
        }
    }
}
