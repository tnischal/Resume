package dev.nischal.portfolio.project3.service.generation.validation.rules;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.service.generation.validation.MarkdownDoc;
import dev.nischal.portfolio.project3.service.generation.validation.ValidationRule;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/** Structured outputs (requirement lists, RACI, test cases) are tables, so they export to Excel and Jira. */
@Component
@Order(3)
public class TableRule implements ValidationRule {

    @Override
    public String name() {
        return "Tables";
    }

    @Override
    public boolean appliesTo(TaskDefinition task) {
        return task.hasRule("table");
    }

    @Override
    public List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context) {
        return doc.hasTable() ? List.of() : List.of(ValidationIssue.error(name(), "Expected at least one Markdown table."));
    }
}
