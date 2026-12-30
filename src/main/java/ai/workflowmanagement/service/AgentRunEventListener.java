package ai.workflowmanagement.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Only fires once the transaction that moved the issue into an auto-start
 * status has actually committed, so the async execution thread's own
 * connection can see the row. Firing on the event itself (pre-commit) is
 * what caused the original "issue not found" race.
 */
@Component
public class AgentRunEventListener {

    private final ClaudeAgentExecutionService claudeAgentExecutionService;

    public AgentRunEventListener(ClaudeAgentExecutionService claudeAgentExecutionService) {
        this.claudeAgentExecutionService = claudeAgentExecutionService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAgentRunRequested(AgentRunRequestedEvent event) {
        claudeAgentExecutionService.runAsync(event.issueId());
    }
}
