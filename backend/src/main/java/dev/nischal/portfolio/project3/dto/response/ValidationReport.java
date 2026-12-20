package dev.nischal.portfolio.project3.dto.response;

import java.util.ArrayList;
import java.util.List;

/**
 * Result of validating a draft. Passed means no errors; the score is a quick quality signal (100 minus 20 per error and
 * 5 per warning).
 *
 * @param checks names of the checks that ran
 */
public record ValidationReport(boolean passed, int score, List<ValidationIssue> issues, List<String> checks) {

    public static ValidationReport of(List<ValidationIssue> issues, List<String> checks) {
        long errors = issues.stream().filter(i -> i.severity() == ValidationIssue.Severity.ERROR).count();
        long warnings = issues.stream().filter(i -> i.severity() == ValidationIssue.Severity.WARNING).count();
        int score = (int) Math.max(0, 100 - 20 * errors - 5 * warnings);
        return new ValidationReport(errors == 0, score, List.copyOf(issues), List.copyOf(checks));
    }

    public static ValidationReport empty() {
        return new ValidationReport(true, 100, List.of(), List.of());
    }

    public List<ValidationIssue> errors() {
        return issues.stream().filter(i -> i.severity() == ValidationIssue.Severity.ERROR).toList();
    }

    /** This report plus more issues (e.g. from the AI reviewer) and the checks that found them. */
    public ValidationReport plus(List<ValidationIssue> more, String check) {
        List<ValidationIssue> all = new ArrayList<>(issues);
        all.addAll(more);
        List<String> allChecks = new ArrayList<>(checks);
        allChecks.add(check);
        return of(all, allChecks);
    }
}
