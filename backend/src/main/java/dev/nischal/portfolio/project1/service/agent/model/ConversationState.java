package dev.nischal.portfolio.project1.service.agent.model;

import java.util.HashMap;
import java.util.Map;

/** What the agent remembers across turns of one conversation. */
public final class ConversationState {
    private final Map<Long, String> claimByOrder = new HashMap<>();
    private boolean injectionPenalised;

    /** Stores this turn's claim for the order and returns the previous one (null if first). */
    public synchronized String rememberClaim(Long orderId, String intent) {
        return claimByOrder.put(orderId, intent);
    }

    /** True the first time only, so an injection attempt costs trust once per conversation. */
    public synchronized boolean firstInjection() {
        if (injectionPenalised) return false;
        injectionPenalised = true;
        return true;
    }
}
