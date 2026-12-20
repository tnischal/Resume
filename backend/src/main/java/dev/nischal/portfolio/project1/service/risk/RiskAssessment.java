package dev.nischal.portfolio.project1.service.risk;

import dev.nischal.portfolio.project1.service.trust.TrustTier;

import java.math.BigDecimal;
import java.util.List;

public record RiskAssessment(
        List<Check> hardChecks,
        List<Signal> signals,
        int score,
        TrustTier trustTier,
        Decision decision,
        BigDecimal autoApproveLimit,
        BigDecimal refundable,
        boolean fraudSignal,
        String explanation) {

    public record Check(String name, boolean passed, String detail) { }

    public record Signal(String label, int points) { }

    public enum Decision {
        AUTO_APPROVE, ASK_EVIDENCE, HELP_DESK_REVIEW, FRAUD_REVIEW, DENY_NO_PURCHASE, DENY_INELIGIBLE
    }
}
