package dev.nischal.portfolio.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money formatting shared by replies, tickets and traffic events. */
public final class Money {
    private Money() { }

    /** 1234.5 -> "1234.50" */
    public static String format(BigDecimal amount) {
        return amount == null ? "0.00" : amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /** 1234.5 -> "$1234.50" */
    public static String usd(BigDecimal amount) {
        return "$" + format(amount);
    }
}
