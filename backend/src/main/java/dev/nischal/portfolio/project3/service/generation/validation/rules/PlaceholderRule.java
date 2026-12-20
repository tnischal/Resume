package dev.nischal.portfolio.project3.service.generation.validation.rules;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.service.generation.validation.MarkdownDoc;
import dev.nischal.portfolio.project3.service.generation.validation.ValidationRule;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/** Counts the [TBD: ...] gaps the agent left instead of inventing facts. */
@Component
@Order(7)
public class PlaceholderRule implements ValidationRule {

    private static final Pattern TBD = Pattern.compile("\\[TBD\\b", Pattern.CASE_INSENSITIVE);
    private static final int MANY = 8;

    @Override
    public String name() {
        return "Gaps marked TBD";
    }

    @Override
    public boolean appliesTo(TaskDefinition task) {
        return true;
    }

    @Override
    public List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context) {
        long count = TBD.matcher(doc.prose()).results().count();
        if (count == 0) return List.of();
        String msg = count + " gap" + (count == 1 ? "" : "s") + " marked [TBD]: answer the open questions and regenerate to fill them.";
        return List.of(count >= MANY ? ValidationIssue.warning(name(), msg) : ValidationIssue.info(name(), msg));
    }
}
