package dev.nischal.portfolio.project1.service.trust;

import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.TrustEvent;

import java.time.Instant;
import java.util.List;

/** Persistent Customer Trust Score (0..100). Every change is stored as a {@link TrustEvent} with a reason. */
public interface TrustService {

    /** Adds {@code delta} (clamped to 0..100) and records why. */
    TrustEvent apply(Customer customer, int delta, String reason, String actor);

    /** Help Desk sets an exact score. */
    TrustEvent override(Customer customer, int newScore, String note, String actor);

    /** Records a past event without changing the live score (seeding history). */
    TrustEvent record(Long customerId, int delta, String reason, int scoreAfter, String actor, Instant at);

    List<TrustEvent> history(Long customerId);
}
