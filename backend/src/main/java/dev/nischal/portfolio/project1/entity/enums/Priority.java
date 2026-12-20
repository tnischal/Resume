package dev.nischal.portfolio.project1.entity.enums;

/** Ticket and notification priority. */
public enum Priority {
    LOW, MEDIUM, HIGH, CRITICAL;

    /** One level higher, capped at CRITICAL. */
    public Priority bump() {
        return this == CRITICAL ? CRITICAL : values()[ordinal() + 1];
    }
}
