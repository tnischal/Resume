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

/** Diagrams are Mermaid blocks of a known type, so the page can draw them and they paste into Confluence. */
@Component
@Order(4)
public class MermaidRule implements ValidationRule {

    private static final Set<String> TYPES = Set.of("flowchart", "graph", "sequencediagram", "erdiagram", "classdiagram",
            "statediagram", "statediagram-v2", "gantt", "journey", "mindmap", "timeline", "quadrantchart");

    @Override
    public String name() {
        return "Diagrams (Mermaid)";
    }

    @Override
    public boolean appliesTo(TaskDefinition task) {
        return task.hasRule("mermaid");
    }

    @Override
    public List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context) {
        List<MarkdownDoc.CodeBlock> diagrams = doc.codeBlocks().stream().filter(b -> b.language().equals("mermaid")).toList();
        if (diagrams.isEmpty()) return List.of(ValidationIssue.error(name(), "Expected a ```mermaid diagram."));
        List<ValidationIssue> issues = new ArrayList<>();
        for (int i = 0; i < diagrams.size(); i++) {
            String body = diagrams.get(i).body().strip();
            String first = body.isEmpty() ? "" : body.split("\\s+", 2)[0].toLowerCase();
            if (!TYPES.contains(first)) {
                issues.add(ValidationIssue.error(name(), "Diagram " + (i + 1) + " does not start with a Mermaid diagram type (got \"" + first + "\")."));
            } else if (body.lines().count() < 3) {
                issues.add(ValidationIssue.warning(name(), "Diagram " + (i + 1) + " has almost no steps."));
            }
        }
        return issues;
    }
}
