package dev.nischal.portfolio.project1.service.sandbox.seed;

import dev.nischal.portfolio.common.util.Dates;
import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.service.trust.TrustRules;
import dev.nischal.portfolio.project1.service.trust.TrustService;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Replays the Trust Score rules over a customer's purchase history from before the sandbox existed.
 * Only the summary is stored on the customer (orders / returns in 12 months), so the tables stay small,
 * but every point is recorded as a trust event so the score is explainable.
 */
@Component
public class TrustHistoryReplayer {

    private static final String ACTOR = "system";
    private static final int ONE_YEAR = 365;

    private final CustomerDao customers;
    private final TrustService trust;

    public TrustHistoryReplayer(CustomerDao customers, TrustService trust) {
        this.customers = customers;
        this.trust = trust;
    }

    public Customer replay(Customer c, int kept, int returned, int recentClaims) {
        long age = c.accountAgeDays();
        Instant historyAt = Instant.now().minus(Duration.ofDays(Math.max(3, Math.min(age - 1, 200))));
        Score score = new Score(c, c.getTrustScore());

        int keptPts = Math.min(TrustRules.KEPT_HISTORY_CAP, kept * TrustRules.ORDER_KEPT);
        score.add(keptPts, kept + " orders delivered and kept (+" + TrustRules.ORDER_KEPT + " each, cap " + TrustRules.KEPT_HISTORY_CAP + ")", historyAt);
        score.add(returned * TrustRules.RETURN, returned + " return(s) (" + TrustRules.RETURN + " each)", historyAt.plus(Duration.ofDays(30)));

        Instant recent = Dates.daysAgo(30);
        if (age > 3 * ONE_YEAR) score.add(TrustRules.ACCOUNT_AGE_3Y_BONUS, "Account age > 3 years", recent);
        else if (age > ONE_YEAR) score.add(TrustRules.ACCOUNT_AGE_1Y_BONUS, "Account age > 1 year", recent);

        int total = kept + returned;
        if (total > 0 && (double) returned / total > TrustRules.HIGH_RETURN_RATE) {
            score.add(TrustRules.HIGH_RETURN_RATE_PENALTY, "Return rate > 30% over 12 months", Dates.daysAgo(5));
        }
        return customers.setHistory(c, total, returned, recentClaims, score.value);
    }

    /** Running score that records a trust event for every non-zero change. */
    private final class Score {
        private final Customer customer;
        private int value;

        Score(Customer customer, int value) {
            this.customer = customer;
            this.value = value;
        }

        void add(int points, String reason, Instant at) {
            if (points == 0) return;
            value = TrustRules.clamp(value + points);
            trust.record(customer.getId(), points, reason, value, ACTOR, at);
        }
    }
}
