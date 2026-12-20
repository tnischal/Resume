package dev.nischal.portfolio.project1.service.ticket.action;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Finds the {@link TicketAction} for a suggested-action code. Spring injects every implementation. */
@Component
public class TicketActionRegistry {

    private final Map<String, TicketAction> byCode = new HashMap<>();
    private final TicketAction fallback;

    public TicketActionRegistry(List<TicketAction> actions, NoOpAction fallback) {
        this.fallback = fallback;
        for (TicketAction a : actions) {
            for (String code : a.codes()) {
                TicketAction prev = byCode.put(code, a);
                if (prev != null && prev != a) {
                    throw new IllegalStateException("Two ticket actions claim code " + code);
                }
            }
        }
    }

    public TicketAction forCode(String code) {
        return code == null ? fallback : byCode.getOrDefault(code, fallback);
    }
}
