package dev.nischal.portfolio.project3.service.generation;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds and masks card numbers (Luhn-checked) and US social security numbers before text reaches the LLM. */
public final class SensitiveData {

    private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]?){13,19}\\b");
    private static final Pattern SSN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");

    /** Masked text and what was masked. */
    public record Masked(String text, int cards, int ssns) {
        public int total() {
            return cards + ssns;
        }
    }

    private SensitiveData() {
    }

    public static List<String> find(String text) {
        List<String> found = new ArrayList<>();
        if (text == null) return found;
        if (CARD.matcher(text).results().anyMatch(m -> luhn(m.group()))) found.add("a card number");
        if (SSN.matcher(text).find()) found.add("a social security number");
        return found;
    }

    public static Masked mask(String text) {
        if (text == null || text.isEmpty()) return new Masked(text, 0, 0);
        int[] cards = {0};
        Matcher m = CARD.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String digits = m.group().replaceAll("\\D", "");
            String replacement = m.group();
            if (luhn(m.group())) {
                cards[0]++;
                replacement = "[CARD ****" + digits.substring(digits.length() - 4) + "]";
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        Matcher s = SSN.matcher(sb.toString());
        int ssns = (int) SSN.matcher(sb).results().count();
        return new Masked(s.replaceAll("[SSN ***-**-****]"), cards[0], ssns);
    }

    private static boolean luhn(String raw) {
        String digits = raw.replaceAll("\\D", "");
        if (digits.length() < 13 || digits.length() > 19 || digits.chars().distinct().count() == 1) return false;
        int sum = 0;
        boolean dbl = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (dbl && (d *= 2) > 9) d -= 9;
            sum += d;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }
}
