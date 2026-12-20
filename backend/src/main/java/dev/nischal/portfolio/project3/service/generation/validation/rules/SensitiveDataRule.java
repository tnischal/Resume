package dev.nischal.portfolio.project3.service.generation.validation.rules;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.service.generation.SensitiveData;
import dev.nischal.portfolio.project3.service.generation.validation.MarkdownDoc;
import dev.nischal.portfolio.project3.service.generation.validation.ValidationRule;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/** Requirements documents must never carry real card numbers or national ID numbers (a common guardrail). */
@Component
@Order(8)
public class SensitiveDataRule implements ValidationRule {

    @Override
    public String name() {
        return "No sensitive data";
    }

    @Override
    public boolean appliesTo(TaskDefinition task) {
        return true;
    }

    @Override
    public List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context) {
        List<String> found = SensitiveData.find(doc.text());
        return found.isEmpty() ? List.of()
                : List.of(ValidationIssue.error(name(), "Contains what looks like " + String.join(" and ", found) + ". Use masked or sample values."));
    }
}
