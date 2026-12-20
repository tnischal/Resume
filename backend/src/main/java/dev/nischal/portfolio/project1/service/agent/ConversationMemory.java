package dev.nischal.portfolio.project1.service.agent;

import dev.nischal.portfolio.project1.service.agent.model.ConversationState;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Per-conversation memory (in process). In production: Redis with a TTL. */
@Component
public class ConversationMemory {

    private final Map<String, ConversationState> states = new ConcurrentHashMap<>();

    public ConversationState of(String conversationId) {
        return states.computeIfAbsent(conversationId, k -> new ConversationState());
    }

    public void clear() {
        states.clear();
    }
}
