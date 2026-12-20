package dev.nischal.portfolio.project2.util;

/**
 * Escapes regular-expression metacharacters so user text is matched literally by MongoDB.
 */
public final class RegexEscaper {

    private static final String META = "\\^$.|?*+()[]{}/";

    private RegexEscaper() {
    }

    public static String escape(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length() + 8);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (META.indexOf(c) >= 0) {
                sb.append('\\');
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
