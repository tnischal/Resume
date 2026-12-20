package dev.nischal.portfolio.project3.service.generation.validation.rules;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.service.generation.validation.MarkdownDoc;
import dev.nischal.portfolio.project3.service.generation.validation.ValidationRule;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Items carry unique, sequential IDs with the task's prefix (BR-1, FR-1, US-1...), so they can be traced. */
@Component
@Order(2)
public class RequirementIdRule implements ValidationRule {

    @Override
    public String name() {
        return "Requirement IDs";
    }

    @Override
    public boolean appliesTo(TaskDefinition task) {
        return task.hasRule("ids");
    }

    @Override
    public List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context) {
        Set<Integer> numbers = ids(doc.prose(), task.idPrefix());
        if (numbers.isEmpty()) {
            return List.of(ValidationIssue.error(name(), "No IDs with the prefix " + task.idPrefix() + " were found."));
        }
        int max = numbers.stream().mapToInt(Integer::intValue).max().orElse(0);
        if (max - numbers.size() > 2) {
            return List.of(ValidationIssue.warning(name(), "IDs skip numbers (" + numbers.size() + " IDs up to "
                    + task.idPrefix() + max + "). Check nothing was dropped."));
        }
        return List.of(ValidationIssue.info(name(), numbers.size() + " items with " + task.idPrefix() + " IDs."));
    }

    static Set<Integer> ids(String text, String prefix) {
        Set<Integer> out = new TreeSet<>();
        Matcher m = Pattern.compile("\\b" + Pattern.quote(prefix) + "(\\d{1,4})\\b").matcher(text);
        while (m.find()) out.add(Integer.parseInt(m.group(1)));
        return out;
    }
}
