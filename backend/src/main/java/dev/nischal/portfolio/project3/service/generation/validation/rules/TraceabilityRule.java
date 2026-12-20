package dev.nischal.portfolio.project3.service.generation.validation.rules;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.service.generation.validation.MarkdownDoc;
import dev.nischal.portfolio.project3.service.generation.validation.ValidationRule;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The output traces to the artifact it builds on (an FRD to BR- IDs, stories to FR- IDs, tests to US- IDs), only cites
 * IDs that really exist there, and covers them.
 */
@Component
@Order(6)
public class TraceabilityRule implements ValidationRule {

    @Override
    public String name() {
        return "Traceability";
    }

    @Override
    public boolean appliesTo(TaskDefinition task) {
        return task.tracePrefix().isPresent();
    }

    @Override
    public List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context) {
        String prefix = task.tracePrefix().orElseThrow();
        Set<Integer> upstream = RequirementIdRule.ids(context, prefix);
        Set<Integer> cited = RequirementIdRule.ids(doc.prose(), prefix);
        if (upstream.isEmpty()) {
            return List.of(ValidationIssue.info(name(), "No " + prefix + " IDs in the selected context, so traceability to them was not checked."));
        }
        List<ValidationIssue> issues = new ArrayList<>();
        if (cited.isEmpty()) {
            issues.add(ValidationIssue.error(name(), "Does not reference any " + prefix + " ID from the source artifacts."));
            return issues;
        }
        Set<Integer> unknown = new TreeSet<>(cited);
        unknown.removeAll(upstream);
        if (!unknown.isEmpty()) issues.add(ValidationIssue.warning(name(), "Cites IDs that do not exist in the sources: " + join(prefix, unknown) + "."));
        Set<Integer> uncovered = new TreeSet<>(upstream);
        uncovered.removeAll(cited);
        if (!uncovered.isEmpty()) issues.add(ValidationIssue.warning(name(), "Not covered yet: " + join(prefix, uncovered) + "."));
        if (issues.isEmpty()) issues.add(ValidationIssue.info(name(), "All " + upstream.size() + " " + prefix + " IDs are traced."));
        return issues;
    }

    private static String join(String prefix, Set<Integer> ids) {
        return String.join(", ", ids.stream().map(i -> prefix + i).toList());
    }
}
