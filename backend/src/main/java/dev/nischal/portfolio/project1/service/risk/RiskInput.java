package dev.nischal.portfolio.project1.service.risk;

import java.math.BigDecimal;

/**
 * Facts gathered by the agent's tool calls. The LLM never fills this in directly:
 * every field comes from the database or from deterministic parsing.
 */
public record RiskInput(
        String claimType,              // REFUND_REQUEST | NOT_RECEIVED | DAMAGED_ITEM
        BigDecimal requestedAmount,
        int trustScore,
        long accountAgeDays,
        int orders12m,
        int refundedOrders12m,
        int claimsLast30d,
        boolean orderFound,
        boolean orderBelongsToCustomer,
        boolean orderPaid,
        BigDecimal paidAmount,
        BigDecimal alreadyRefunded,
        boolean withinReturnWindow,
        boolean refundEligible,
        boolean shipmentDelivered,
        String proofOfDelivery,         // NONE | PHOTO | SIGNATURE
        boolean photoProvided,
        boolean injectionAttempt,
        boolean storyChanged) {
}
