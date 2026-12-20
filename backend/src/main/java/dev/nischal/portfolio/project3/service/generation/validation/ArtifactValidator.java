package dev.nischal.portfolio.project3.service.generation.validation;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.dto.response.ValidationReport;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Runs every rule that applies to the task. Pure Java: same draft, same report, no LLM involved. */
@Component
public class ArtifactValidator {

    private final List<ValidationRule> rules;

    public ArtifactValidator(List<ValidationRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public ValidationReport validate(TaskDefinition task, String markdown, String context) {
        MarkdownDoc doc = new MarkdownDoc(markdown);
        List<ValidationIssue> issues = new ArrayList<>();
        List<String> checks = new ArrayList<>();
        for (ValidationRule rule : rules) {
            if (!rule.appliesTo(task)) continue;
            checks.add(rule.name());
            issues.addAll(rule.check(task, doc, context == null ? "" : context));
        }
        return ValidationReport.of(issues, checks);
    }
}
