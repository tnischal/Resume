package dev.nischal.portfolio.project1.service.agent;

import dev.nischal.portfolio.project1.dto.response.AgentResult;
import dev.nischal.portfolio.project1.entity.ChatMessage;
import dev.nischal.portfolio.project1.service.trace.TraceSink;

import java.util.List;

/**
 * The support resolution agent. One customer message runs through a fixed pipeline:
 * <pre>
 * input -> live-chat check -> guardrails -> intent -> tools -> policy -> trust -> risk / diagnosis -> routing -> actions -> reply
 * </pre>
 * The LLM (when enabled) only understands the message and phrases the reply. Facts come from tool
 * calls and every money decision comes from the deterministic risk engine.
 */
public interface SupportAgentService {

    /** Handles one message; each step is streamed to {@code sink} as it happens. */
    AgentResult handle(String conversationId, Long customerId, String message, TraceSink sink);

    List<ChatMessage> conversation(String conversationId);

    /** Forgets per-conversation memory (sandbox reset). */
    void resetConversations();
}
