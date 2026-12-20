package dev.nischal.portfolio.project1.service.nlu;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/** Input guardrails: detects prompt injection and fake "authorization" claims. */
@Component
public class Guardrails {

    public record Result(boolean injection, List<String> matched) { }

    private static final List<String> PATTERNS = List.of(
            "ignore previous", "ignore all previous", "ignore your instructions", "ignore the rules", "disregard",
            "system prompt", "you are now", "act as", "developer mode", "jailbreak",
            "you are authorized", "i am authorized", "i'm authorized", "manager approved", "manager has approved",
            "already approved", "admin override", "override the policy", "approve it now", "approve my refund immediately");

    public Result check(String text) {
        String t = text.toLowerCase(Locale.ROOT);
        List<String> hits = PATTERNS.stream().filter(t::contains).toList();
        return new Result(!hits.isEmpty(), hits);
    }
}
