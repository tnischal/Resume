package dev.nischal.portfolio.common.util;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Date helpers for customer-facing text. */
public final class Dates {
    private Dates() { }

    /** "Dec 14" in the store's time zone. */
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d").withZone(ZoneId.of("America/Chicago"));

    public static String day(Instant t) {
        return t == null ? "-" : DAY.format(t);
    }

    public static long daysSince(Instant t) {
        return t == null ? 0 : Duration.between(t, Instant.now()).toDays();
    }

    public static Instant daysAgo(long days) {
        return Instant.now().minus(Duration.ofDays(days));
    }
}
