package dev.nischal.portfolio.supportagent.trust;

import dev.nischal.portfolio.supportagent.domain.Customer;
import dev.nischal.portfolio.supportagent.domain.CustomerRepository;
import dev.nischal.portfolio.supportagent.domain.TrustEvent;
import dev.nischal.portfolio.supportagent.domain.TrustEventRepository;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Persistent Customer Trust Score (0..100).
 * New customers start at 60. Every change is stored as a TrustEvent with a reason.
 */
@Service
public class TrustService {

    public static final int START = 60;
    public static final int ORDER_KEPT = 2;
    public static final int RETURN = -5;
    public static final int LEGIT_RETURN = -2;
    public static final int FALSE_CLAIM = -20;
    public static final int CHARGEBACK = -25;
    public static final int ABUSE = -10;

    /** Rules shown on the project page and in the trace, so the scoring is never a black box. */
    public static final List<Map<String, Object>> RULES = List.of(
            Map.of("rule", "New customer starting score", "points", START),
            Map.of("rule", "Order kept (delivered, not returned)", "points", ORDER_KEPT),
            Map.of("rule", "Return", "points", RETURN),
            Map.of("rule", "Legit return (carrier-confirmed damage)", "points", LEGIT_RETURN),
            Map.of("rule", "Refund claim proven false (Fraud team)", "points", FALSE_CLAIM),
            Map.of("rule", "Chargeback", "points", CHARGEBACK),
            Map.of("rule", "Abusive / prompt-injection attempt in chat", "points", ABUSE));

    private final CustomerRepository customers;
    private final TrustEventRepository events;
    private final ChangeTracker tracker;

    public TrustService(CustomerRepository customers, TrustEventRepository events, ChangeTracker tracker) {
        this.customers = customers;
        this.events = events;
        this.tracker = tracker;
    }

    public TrustEvent apply(Customer c, int delta, String reason, String actor) {
        Map<String, Object> before = tracker.snapshot(c);
        int next = clamp(c.getTrustScore() + delta);
        c.setTrustScore(next);
        customers.save(c);
        tracker.updated("customers", c.getId(), before, c);
        return record(c.getId(), delta, reason, next, actor, Instant.now());
    }

    public TrustEvent override(Customer c, int newScore, String note, String actor) {
        int delta = clamp(newScore) - c.getTrustScore();
        return apply(c, delta, "Manual override: " + note, actor);
    }

    /** Used by the seeder to build a believable history without touching the change tracker. */
    public TrustEvent record(Long customerId, int delta, String reason, int scoreAfter, String actor, Instant at) {
        TrustEvent e = new TrustEvent();
        e.setCustomerId(customerId);
        e.setDelta(delta);
        e.setReason(reason);
        e.setScoreAfter(scoreAfter);
        e.setActor(actor);
        e.setCreatedAt(at);
        events.save(e);
        tracker.inserted("trust_events", e.getId(), e);
        return e;
    }

    public List<TrustEvent> history(Long customerId) {
        return events.findByCustomerIdOrderByIdAsc(customerId);
    }

    public static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
