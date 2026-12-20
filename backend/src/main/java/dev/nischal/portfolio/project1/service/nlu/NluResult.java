package dev.nischal.portfolio.project1.service.nlu;

import java.math.BigDecimal;

/**
 * @param intent one of REFUND_STATUS, REFUND_REQUEST, NOT_RECEIVED, DAMAGED_ITEM, DOUBLE_CHARGE, ORDER_STATUS, GENERAL
 */
public record NluResult(String intent, Long orderId, BigDecimal amount, boolean photoProvided,
                        boolean angry, double confidence, String source) {

    public static final java.util.List<String> INTENTS = java.util.List.of(
            "REFUND_STATUS", "REFUND_REQUEST", "NOT_RECEIVED", "DAMAGED_ITEM", "DOUBLE_CHARGE", "ORDER_STATUS", "GENERAL");

    public boolean isMoneyClaim() {
        return intent.equals("REFUND_REQUEST") || intent.equals("NOT_RECEIVED") || intent.equals("DAMAGED_ITEM");
    }
}
