package dev.nischal.portfolio.project1.service.nlu;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Masks PII before anything is logged or sent to an LLM. */
@Component
public class PiiMasker {

    public record Masked(String text, List<String> masked) { }

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+");
    private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]?){13,16}\\b");
    private static final Pattern PHONE = Pattern.compile("\\(?\\b\\d{3}\\)?[ .-]?\\d{3}[ .-]?\\d{4}\\b");

    public Masked mask(String text) {
        List<String> found = new ArrayList<>();
        String out = replace(EMAIL, text, "[EMAIL]", "email", found);
        out = replace(CARD, out, "[CARD]", "card number", found);
        out = replace(PHONE, out, "[PHONE]", "phone", found);
        return new Masked(out, found);
    }

    private static String replace(Pattern p, String in, String token, String label, List<String> found) {
        Matcher m = p.matcher(in);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            found.add(label);
            m.appendReplacement(sb, Matcher.quoteReplacement(token));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
