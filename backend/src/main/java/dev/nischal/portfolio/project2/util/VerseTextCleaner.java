package dev.nischal.portfolio.project2.util;

/**
 * Some verse cells carry the romanised transliteration after the Devanagari text.
 * For display we keep only the Devanagari part.
 */
public final class VerseTextCleaner {

    private VerseTextCleaner() {
    }

    public static String devanagariOnly(String verse) {
        if (verse == null) {
            return "";
        }
        int cut = -1;
        for (int i = 0; i + 2 < verse.length(); i++) {
            if (isLatin(verse.charAt(i)) && isLatin(verse.charAt(i + 1)) && isLatin(verse.charAt(i + 2))) {
                cut = i;
                break;
            }
        }
        String text = cut > 0 ? verse.substring(0, cut) : verse;
        return text.strip();
    }

    private static boolean isLatin(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }
}
