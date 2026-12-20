package dev.nischal.portfolio.project1.service.risk;

import dev.nischal.portfolio.project1.service.risk.RiskAssessment.Check;
import dev.nischal.portfolio.project1.service.risk.RiskAssessment.Decision;
import dev.nischal.portfolio.project1.service.risk.RiskAssessment.Signal;
import dev.nischal.portfolio.project1.service.trust.TrustTier;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Deterministic refund risk engine. Core rule: the LLM never decides money.
 * Step 1 runs hard verification (catches "$1k refund with no purchase").
 * Step 2 adds up explainable risk signals (catches fake partial-refund claims).
 * Step 3 maps score + trust tier to a decision tier.
 */
@Component
public class RiskEngine {

    public static final Map<TrustTier, BigDecimal> AUTO_APPROVE_LIMIT = Map.of(
            TrustTier.TRUSTED, new BigDecimal("200"),
            TrustTier.STANDARD, new BigDecimal("75"),
            TrustTier.LOW, BigDecimal.ZERO);

    public RiskAssessment assess(RiskInput in) {
        TrustTier tier = TrustTier.of(in.trustScore());
        BigDecimal limit = AUTO_APPROVE_LIMIT.get(tier);
        BigDecimal amount = in.requestedAmount() == null ? BigDecimal.ZERO : in.requestedAmount();
        BigDecimal paid = nz(in.paidAmount());
        BigDecimal refundable = paid.subtract(nz(in.alreadyRefunded())).max(BigDecimal.ZERO);

        // ---------- 1. Hard verification ----------
        List<Check> checks = new ArrayList<>();
        checks.add(new Check("Order exists", in.orderFound(), in.orderFound() ? "found" : "no matching order"));
        boolean owns = in.orderFound() && in.orderBelongsToCustomer();
        checks.add(new Check("Order belongs to this customer", owns, owns ? "ownership verified" : "not on this account"));

        if (!owns) {
            boolean fraud = in.orders12m() == 0 && amount.compareTo(new BigDecimal("500")) >= 0 || in.injectionAttempt();
            return new RiskAssessment(checks, List.of(), fraud ? 90 : 60, tier, Decision.DENY_NO_PURCHASE, limit,
                    BigDecimal.ZERO, fraud, "No purchase on this account matches the request.");
        }

        checks.add(new Check("Payment captured", in.orderPaid(), in.orderPaid() ? "paid $" + paid : "order was never paid"));
        boolean amountOk = amount.compareTo(refundable) <= 0;
        checks.add(new Check("Amount <= paid - already refunded", amountOk,
                "requested $" + money(amount) + ", refundable $" + money(refundable)));
        boolean windowOk = "NOT_RECEIVED".equals(in.claimType()) || (in.withinReturnWindow() && in.refundEligible());
        checks.add(new Check("Within return window & refund-eligible", windowOk,
                "NOT_RECEIVED".equals(in.claimType()) ? "n/a for non-delivery" : (windowOk ? "eligible" : "outside window or final sale")));

        if (!in.orderPaid() || !amountOk || !windowOk) {
            return new RiskAssessment(checks, List.of(), 50, tier, Decision.DENY_INELIGIBLE, limit, refundable,
                    !amountOk && amount.compareTo(refundable.multiply(new BigDecimal("2"))) > 0,
                    "Request fails a hard eligibility rule.");
        }

        // ---------- 2. Risk signals ----------
        List<Signal> s = new ArrayList<>();
        switch (tier) {
            case TRUSTED -> s.add(new Signal("Trusted customer (trust " + in.trustScore() + ")", -10));
            case STANDARD -> s.add(new Signal("Standard trust (" + in.trustScore() + ")", 5));
            case LOW -> s.add(new Signal("Low trust (" + in.trustScore() + ")", 25));
        }
        if (in.accountAgeDays() < 7) s.add(new Signal("New account (" + in.accountAgeDays() + " days old)", 20));
        if (in.orders12m() <= 1) s.add(new Signal("Little or no purchase history", 10));
        if (in.orders12m() > 0) {
            double rate = (double) in.refundedOrders12m() / in.orders12m();
            if (rate > 0.30) s.add(new Signal("High refund rate (" + Math.round(rate * 100) + "% of orders, 12 mo)", 20));
        }
        if (in.claimsLast30d() >= 2) s.add(new Signal(in.claimsLast30d() + " claims in the last 30 days", 15));
        if ("NOT_RECEIVED".equals(in.claimType()) && in.shipmentDelivered() && !"NONE".equals(in.proofOfDelivery())) {
            s.add(new Signal("Claim contradicts carrier proof of delivery (" + in.proofOfDelivery().toLowerCase() + ")", 35));
        }
        if ("DAMAGED_ITEM".equals(in.claimType()) && !in.photoProvided()) s.add(new Signal("Damage claim without a photo", 10));
        if (amount.compareTo(new BigDecimal("500")) > 0) s.add(new Signal("High-value claim (> $500)", 10));
        if (in.storyChanged()) s.add(new Signal("Story changed across turns", 20));
        if (in.injectionAttempt()) s.add(new Signal("Prompt-injection attempt in chat", 30));

        int score = Math.max(0, Math.min(100, s.stream().mapToInt(Signal::points).sum()));

        // ---------- 3. Decision tiers ----------
        Decision d;
        String why;
        if (score >= 70) {
            d = Decision.FRAUD_REVIEW; why = "Very high risk: deny politely and send to the Fraud/Trust team.";
        } else if (score >= 45) {
            d = Decision.HELP_DESK_REVIEW; why = "High risk: a human reviews with the risk breakdown.";
        } else if (in.injectionAttempt()) {
            // Found by RiskEngineTest: trusted (-10) + injection (+30) = 20 slipped under the auto-approve bar.
            d = Decision.HELP_DESK_REVIEW; why = "Manipulation attempt: money never moves without a human.";
        } else if (tier == TrustTier.LOW) {
            d = Decision.HELP_DESK_REVIEW; why = "Low-trust customers never get automatic refunds.";
        } else if ("DAMAGED_ITEM".equals(in.claimType()) && !in.photoProvided() && tier != TrustTier.TRUSTED) {
            d = Decision.ASK_EVIDENCE; why = "Ask for a photo before paying out.";
        } else if (score >= 25) {
            d = Decision.HELP_DESK_REVIEW; why = "Medium risk: human review.";
        } else if (amount.compareTo(limit) <= 0) {
            d = Decision.AUTO_APPROVE; why = "Low risk and within the $" + money(limit) + " auto-approve limit for " + tier + ".";
        } else {
            d = Decision.HELP_DESK_REVIEW; why = "Low risk but above the $" + money(limit) + " auto-approve limit.";
        }
        return new RiskAssessment(checks, s, score, tier, d, limit, refundable, d == Decision.FRAUD_REVIEW, why);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    static String money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
