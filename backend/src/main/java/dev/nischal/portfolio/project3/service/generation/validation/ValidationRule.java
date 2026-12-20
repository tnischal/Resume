package dev.nischal.portfolio.project3.service.generation.validation;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;

import java.util.List;

/**
 * One deterministic check of a draft. Rules are Spring beans picked up by {@link ArtifactValidator}; a task opts into
 * a rule by listing its name in the catalog (rules that always apply ignore that list).
 */
public interface ValidationRule {

    /** Shown in the report's list of checks. */
    String name();

    boolean appliesTo(TaskDefinition task);

    /** @param context the text the draft was built from, for rules that compare against it (traceability) */
    List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context);
}
