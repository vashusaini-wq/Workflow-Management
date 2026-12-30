package ai.workflowmanagement.service;

import java.util.UUID;

/** Published when an issue enters an auto-start status while assigned to an agent. */
public record AgentRunRequestedEvent(UUID issueId) {
}
