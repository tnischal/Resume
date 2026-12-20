package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.project1.entity.TrustEvent;
import dev.nischal.portfolio.project1.repo.TrustEventRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public class TrustEventDao extends TrackedDao<TrustEvent, TrustEventRepository> {

    public TrustEventDao(TrustEventRepository repository, ChangeTracker tracker) {
        super(repository, tracker, "trust_events", "trust event");
    }

    public TrustEvent record(Long customerId, int delta, String reason, int scoreAfter, String actor, Instant at) {
        TrustEvent e = new TrustEvent();
        e.setCustomerId(customerId);
        e.setDelta(delta);
        e.setReason(reason);
        e.setScoreAfter(scoreAfter);
        e.setActor(actor);
        e.setCreatedAt(at);
        return insert(e);
    }

    public List<TrustEvent> history(Long customerId) {
        return repository.findByCustomerIdOrderByIdAsc(customerId);
    }
}
