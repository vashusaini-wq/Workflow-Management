package ai.workflowmanagement.dto;

import ai.workflowmanagement.domain.ExecutionLog;
import ai.workflowmanagement.domain.ExecutionResult;

import java.time.Instant;
import java.util.UUID;

public final class ExecutionLogDtos {

    private ExecutionLogDtos() {
    }

    public record Response(UUID id, UUID issueId, String model, String prompt, String output,
                            ExecutionResult status, String error, Long durationMs, Instant createdAt) {
        public static Response from(ExecutionLog e) {
            return new Response(e.getId(), e.getIssueId(), e.getModel(), e.getPrompt(), e.getOutput(), e.getStatus(),
                    e.getError(), e.getDurationMs(), e.getCreatedAt());
        }
    }
}
