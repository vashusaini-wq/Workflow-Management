package ai.workflowmanagement.service;

import java.util.List;

/** Minimal request/response shapes for the Anthropic Messages API. */
final class AnthropicMessages {

    private AnthropicMessages() {
    }

    record Request(String model, int max_tokens, List<Message> messages) {
    }

    record Message(String role, String content) {
    }

    record Response(List<ContentBlock> content, String stop_reason, ErrorBody error) {
    }

    record ContentBlock(String type, String text) {
    }

    record ErrorBody(String type, String message) {
    }
}
