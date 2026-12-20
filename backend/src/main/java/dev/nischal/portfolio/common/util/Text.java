package dev.nischal.portfolio.common.util;

/** Small string helpers used across projects. */
public final class Text {
    private Text() { }

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    public static String blankToNull(String s) {
        return isBlank(s) ? null : s;
    }

    public static String abbreviate(String s, int max) {
        if (s == null || s.length() <= max) return s;
        return s.substring(0, max - 1) + "…";
    }

    /** "REFUND_REQUEST" -> "refund request" */
    public static String humanize(String enumName) {
        return enumName == null ? "" : enumName.toLowerCase().replace('_', ' ');
    }
}
