package dev.nischal.portfolio.project3.dto.response;

/**
 * One finding about a draft.
 *
 * @param source RULES (deterministic Java checks) or AI_REVIEW (an LLM reviewer reading against the guardrails)
 */
public record ValidationIssue(Severity severity, String rule, String message, Source source) {

    public enum Severity { ERROR, WARNING, INFO }

    public enum Source { RULES, AI_REVIEW }

    public static ValidationIssue error(String rule, String message) {
        return new ValidationIssue(Severity.ERROR, rule, message, Source.RULES);
    }

    public static ValidationIssue warning(String rule, String message) {
        return new ValidationIssue(Severity.WARNING, rule, message, Source.RULES);
    }

    public static ValidationIssue info(String rule, String message) {
        return new ValidationIssue(Severity.INFO, rule, message, Source.RULES);
    }
}
