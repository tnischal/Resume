package dev.nischal.portfolio.project3.dto.catalog;

import java.util.List;
import java.util.Optional;

/**
 * A BA task as configuration: what to ask, which sections to write, which rules to validate against and which earlier
 * artifacts it builds on. Adding a task means adding an entry to {@code project3/task-catalog.json}, not new code.
 *
 * @param core        hand-tuned flagship task (BRD, FRD, user stories, process map, UAT cases)
 * @param idPrefix    prefix for requirement IDs (BR-, FR-, US-...), or null when the output has none
 * @param rules       validation rules: {@code ids}, {@code table}, {@code mermaid}, {@code gherkin}, {@code user-story},
 *                    {@code trace:<prefix>} (must reference IDs of an earlier artifact)
 * @param buildsOn    task keys whose artifacts are pre-selected as context
 * @param mustKnow    facts the agent must have before drafting; missing ones become clarifying questions
 * @param guidance    task-specific writing instructions
 * @param webResearch the model may search the web and cite sources
 */
public record TaskDefinition(String key, String name, String phase, String summary, boolean core, String idPrefix,
                             List<String> sections, List<TaskField> fields, List<String> rules, List<String> buildsOn,
                             List<String> mustKnow, String guidance, boolean webResearch) {

    public TaskDefinition {
        sections = List.copyOf(sections);
        fields = fields == null ? List.of() : List.copyOf(fields);
        rules = rules == null ? List.of() : List.copyOf(rules);
        buildsOn = buildsOn == null ? List.of() : List.copyOf(buildsOn);
        mustKnow = mustKnow == null ? List.of() : List.copyOf(mustKnow);
        guidance = guidance == null ? "" : guidance;
    }

    public boolean hasRule(String rule) {
        return rules.contains(rule);
    }

    /** The ID prefix this task's output must reference, from a {@code trace:<prefix>} rule. */
    public Optional<String> tracePrefix() {
        return rules.stream().filter(r -> r.startsWith("trace:")).map(r -> r.substring(6)).findFirst();
    }

    public Optional<TaskField> field(String fieldKey) {
        return fields.stream().filter(f -> f.key().equals(fieldKey)).findFirst();
    }
}
