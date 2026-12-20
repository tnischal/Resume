package dev.nischal.portfolio.project1.service.trust;

import java.util.List;

/** Trust Score point values. Shown on the project page and in the trace, so scoring is never a black box. */
public final class TrustRules {
    private TrustRules() { }

    public static final int START = 60;
    public static final int ORDER_KEPT = 2;
    public static final int RETURN = -5;
    public static final int LEGIT_RETURN = -2;
    public static final int FALSE_CLAIM = -20;
    public static final int CHARGEBACK = -25;
    public static final int ABUSE = -10;
    /** Kept-order points from history are capped so old volume can't buy unlimited trust. */
    public static final int KEPT_HISTORY_CAP = 20;
    public static final int HIGH_RETURN_RATE_PENALTY = -15;
    public static final double HIGH_RETURN_RATE = 0.30;
    public static final int ACCOUNT_AGE_1Y_BONUS = 5;
    public static final int ACCOUNT_AGE_3Y_BONUS = 10;

    public record Rule(String rule, int points) { }

    public static final List<Rule> ALL = List.of(
            new Rule("New customer starting score", START),
            new Rule("Order kept (delivered, not returned)", ORDER_KEPT),
            new Rule("Return", RETURN),
            new Rule("Legit return (carrier-confirmed damage)", LEGIT_RETURN),
            new Rule("Refund claim proven false (Fraud team)", FALSE_CLAIM),
            new Rule("Chargeback", CHARGEBACK),
            new Rule("Abusive / prompt-injection attempt in chat", ABUSE));

    public static int clamp(int score) {
        return Math.max(0, Math.min(100, score));
    }
}
