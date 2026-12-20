package dev.nischal.portfolio.project3.service.generation.step;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.service.generation.AssembledContext;
import org.springframework.stereotype.Component;

/**
 * Builds a structured skeleton of the deliverable from the task template when no LLM is available: every section,
 * the BA's inputs in the first one, and [TBD] markers with open questions for everything else.
 */
@Component
public class TemplateDrafter {

    public String draft(TaskDefinition task, AssembledContext context, String title) {
        StringBuilder sb = new StringBuilder("# ").append(title).append("\n\n")
                .append("> Template draft: the AI model is not configured on this server, so this is the task's structure ")
                .append("with your inputs. Set OPENAI_API_KEY to have it written for you.\n\n");
        boolean first = true;
        for (String section : task.sections()) {
            sb.append("## ").append(section).append("\n\n");
            if (section.equals("Open Questions")) {
                if (task.mustKnow().isEmpty()) sb.append("- None\n\n");
                task.mustKnow().forEach(m -> sb.append("- Please confirm ").append(m).append(".\n"));
                sb.append('\n');
            } else if (first) {
                sb.append(firstSection(context)).append("\n\n");
                first = false;
            } else if (task.idPrefix() != null && (section.toLowerCase().contains("requirement")
                    || section.toLowerCase().contains("stories") || section.toLowerCase().contains("cases"))) {
                sb.append(idTable(task)).append("\n\n");
            } else {
                sb.append("[TBD: ").append(section.toLowerCase()).append("]\n\n");
            }
        }
        return sb.toString().strip() + "\n";
    }

    private static String firstSection(AssembledContext context) {
        String inputs = context.text().lines()
                .dropWhile(l -> !l.startsWith("=== TASK INPUTS"))
                .skip(1)
                .takeWhile(l -> !l.startsWith("==="))
                .filter(l -> !l.isBlank())
                .reduce("", (a, b) -> a + b + "\n");
        return inputs.isBlank() ? "[TBD: summary]" : inputs.strip();
    }

    private static String idTable(TaskDefinition task) {
        String p = task.idPrefix();
        return "| ID | Description | Priority |\n|---|---|---|\n| " + p + "1 | [TBD] | [TBD] |\n| " + p + "2 | [TBD] | [TBD] |";
    }
}
