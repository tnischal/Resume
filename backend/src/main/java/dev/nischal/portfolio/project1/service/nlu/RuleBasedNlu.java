package dev.nischal.portfolio.project1.service.nlu;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Deterministic intent + entity extraction. Used when no LLM key is set, and as the fallback when the LLM fails. */
@Component
public class RuleBasedNlu {

    private static final Pattern ORDER = Pattern.compile("(?:#|order\\s*(?:no\\.?|number|id)?\\s*#?)\\s*(\\d{3,6})", Pattern.CASE_INSENSITIVE);
    private static final Pattern AMOUNT = Pattern.compile("\\$\\s?(\\d+(?:,\\d{3})*(?:\\.\\d{1,2})?)|(\\d+(?:\\.\\d{1,2})?)\\s?(?:dollars|usd|bucks)",
            Pattern.CASE_INSENSITIVE);

    public NluResult parse(String text) {
        String t = text.toLowerCase(Locale.ROOT);
        Long orderId = null;
        Matcher m = ORDER.matcher(text);
        if (m.find()) orderId = Long.parseLong(m.group(1));

        BigDecimal amount = null;
        Matcher a = AMOUNT.matcher(text);
        if (a.find()) {
            String g = a.group(1) != null ? a.group(1) : a.group(2);
            amount = new BigDecimal(g.replace(",", ""));
        }

        boolean photo = has(t, "photo attached", "attached a photo", "attached photo", "here is a photo", "picture attached", "[photo]", "uploaded a photo");
        boolean angry = has(t, "ridiculous", "worst", "angry", "furious", "unacceptable", "lawyer", "scam", "!!!");

        String intent;
        double conf;
        if (has(t, "charged twice", "double charge", "double-charged", "charged two times", "two charges", "duplicate charge", "billed twice")) {
            intent = "DOUBLE_CHARGE"; conf = 0.93;
        } else if (has(t, "damaged", "broken", "defective", "cracked", "doesn't work", "does not work", "not working")) {
            intent = "DAMAGED_ITEM"; conf = 0.9;
        } else if (has(t, "never arrived", "never received", "not received", "didn't receive", "did not receive", "didn't get", "did not get", "never got", "missing package", "wasn't delivered", "was not delivered", "never came")) {
            intent = "NOT_RECEIVED"; conf = 0.9;
        } else if (has(t, "refund") && has(t, "status", "where is my refund", "when will", "still", "haven't", "have not", "not yet", "waiting", "stuck", "why")) {
            intent = "REFUND_STATUS"; conf = 0.92;
        } else if (has(t, "refund", "money back", "reimburse", "compensation", "partial")) {
            intent = "REFUND_REQUEST"; conf = amount != null ? 0.9 : 0.8;
        } else if (has(t, "where is", "track", "shipping", "shipment", "delivery", "late", "arrive", "package", "status")) {
            intent = "ORDER_STATUS"; conf = 0.85;
        } else {
            intent = "GENERAL"; conf = 0.6;
        }
        return new NluResult(intent, orderId, amount, photo, angry, conf, "rules");
    }

    private static boolean has(String t, String... needles) {
        for (String n : needles) if (t.contains(n)) return true;
        return false;
    }
}
