package dev.nischal.portfolio.project3.service.generation.validation.rules;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.service.generation.validation.MarkdownDoc;
import dev.nischal.portfolio.project3.service.generation.validation.ValidationRule;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Every section the task's template requires is present and not empty. */
@Component
@Order(1)
public class RequiredSectionsRule implements ValidationRule {

    private static final int MIN_BODY_CHARS = 12;

    @Override
    public String name() {
        return "Required sections";
    }

    @Override
    public boolean appliesTo(TaskDefinition task) {
        return true;
    }

    @Override
    public List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context) {
        Map<String, String> sections = doc.sections();
        List<String> missing = new ArrayList<>();
        List<String> empty = new ArrayList<>();
        for (String required : task.sections()) {
            String key = MarkdownDoc.normalise(required);
            String body = sections.entrySet().stream()
                    .filter(e -> e.getKey().equals(key) || e.getKey().startsWith(key) || key.startsWith(e.getKey()) && e.getKey().length() > 3)
                    .map(Map.Entry::getValue).findFirst().orElse(null);
            if (body == null) missing.add(required);
            else if (body.strip().length() < MIN_BODY_CHARS && !body.toLowerCase().contains("none")) empty.add(required);
        }
        List<ValidationIssue> issues = new ArrayList<>();
        if (!missing.isEmpty()) issues.add(ValidationIssue.error(name(), "Missing sections: " + String.join(", ", missing) + "."));
        if (!empty.isEmpty()) issues.add(ValidationIssue.warning(name(), "Sections with almost no content: " + String.join(", ", empty) + "."));
        if (!doc.prose().stripLeading().startsWith("# ")) issues.add(ValidationIssue.info(name(), "The document has no title line."));
        return issues;
    }
}
