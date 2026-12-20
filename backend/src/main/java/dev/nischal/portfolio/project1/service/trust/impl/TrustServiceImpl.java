package dev.nischal.portfolio.project1.service.trust.impl;

import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dao.TrustEventDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.TrustEvent;
import dev.nischal.portfolio.project1.service.trust.TrustRules;
import dev.nischal.portfolio.project1.service.trust.TrustService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class TrustServiceImpl implements TrustService {

    private final CustomerDao customers;
    private final TrustEventDao events;

    public TrustServiceImpl(CustomerDao customers, TrustEventDao events) {
        this.customers = customers;
        this.events = events;
    }

    @Override
    public TrustEvent apply(Customer c, int delta, String reason, String actor) {
        int next = TrustRules.clamp(c.getTrustScore() + delta);
        customers.setTrustScore(c, next);
        return events.record(c.getId(), delta, reason, next, actor, Instant.now());
    }

    @Override
    public TrustEvent override(Customer c, int newScore, String note, String actor) {
        return apply(c, TrustRules.clamp(newScore) - c.getTrustScore(), "Manual override: " + note, actor);
    }

    @Override
    public TrustEvent record(Long customerId, int delta, String reason, int scoreAfter, String actor, Instant at) {
        return events.record(customerId, delta, reason, scoreAfter, actor, at);
    }

    @Override
    public List<TrustEvent> history(Long customerId) {
        return events.history(customerId);
    }
}
