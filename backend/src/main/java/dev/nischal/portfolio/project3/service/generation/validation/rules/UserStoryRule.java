package dev.nischal.portfolio.project3.service.generation.validation.rules;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.service.generation.validation.MarkdownDoc;
import dev.nischal.portfolio.project3.service.generation.validation.ValidationRule;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Each user story uses the "As a ..., I want ..., so that ..." form and has Given/When/Then acceptance criteria.
 * Stories are found by their "### US-n" headings.
 */
@Component
@Order(5)
public class UserStoryRule implements ValidationRule {

    private static final Pattern STORY_FORM = Pattern.compile("(?is)\\bas an?\\b.+?\\bi want\\b.+?\\bso that\\b");
    private static final Pattern GIVEN = Pattern.compile("(?i)\\bgiven\\b");
    private static final Pattern WHEN = Pattern.compile("(?i)\\bwhen\\b");
    private static final Pattern THEN = Pattern.compile("(?i)\\bthen\\b");

    @Override
    public String name() {
        return "User story format & Gherkin";
    }

    @Override
    public boolean appliesTo(TaskDefinition task) {
        return task.hasRule("user-story") || task.hasRule("gherkin");
    }

    @Override
    public List<ValidationIssue> check(TaskDefinition task, MarkdownDoc doc, String context) {
        String prefix = task.idPrefix() == null ? "US-" : task.idPrefix();
        String[] parts = doc.prose().split("(?m)^###\\s+(?=" + Pattern.quote(prefix) + "\\d)");
        if (parts.length < 2) {
            return List.of(ValidationIssue.error(name(), "No stories found. Each story needs a heading like \"### " + prefix + "1: title\"."));
        }
        List<String> badForm = new ArrayList<>();
        List<String> noCriteria = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            String story = parts[i];
            String id = story.split("[\\s:]", 2)[0];
            if (task.hasRule("user-story") && !STORY_FORM.matcher(story).find()) badForm.add(id);
            if (task.hasRule("gherkin") && !(GIVEN.matcher(story).find() && WHEN.matcher(story).find() && THEN.matcher(story).find())) {
                noCriteria.add(id);
            }
        }
        List<ValidationIssue> issues = new ArrayList<>();
        if (!badForm.isEmpty()) issues.add(ValidationIssue.error(name(), "Not in \"As a..., I want..., so that...\" form: " + String.join(", ", badForm) + "."));
        if (!noCriteria.isEmpty()) issues.add(ValidationIssue.error(name(), "Missing Given/When/Then acceptance criteria: " + String.join(", ", noCriteria) + "."));
        if (issues.isEmpty()) issues.add(ValidationIssue.info(name(), (parts.length - 1) + " stories, all in the right form with acceptance criteria."));
        return issues;
    }
}
