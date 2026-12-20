package dev.nischal.portfolio.project3.service.generation;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.dto.response.ValidationReport;
import dev.nischal.portfolio.project3.service.generation.validation.ArtifactValidator;
import dev.nischal.portfolio.project3.service.generation.validation.rules.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ArtifactValidatorTest {

    private final ArtifactValidator validator = new ArtifactValidator(List.of(new RequiredSectionsRule(), new RequirementIdRule(),
            new TableRule(), new MermaidRule(), new UserStoryRule(), new TraceabilityRule(), new PlaceholderRule(), new SensitiveDataRule()));

    private static TaskDefinition stories() {
        return new TaskDefinition("user-stories", "User stories", "Documentation", "", true, "US-",
                List.of("User Stories", "Open Questions"), List.of(), List.of("ids", "user-story", "gherkin", "trace:FR-"),
                List.of(), List.of(), "", false);
    }

    @Test
    void wellFormedStoriesPass() {
        String md = """
                # Stories
                ## User Stories
                ### US-1: Apply in the app
                As a customer, I want to apply in the app, so that I avoid the branch. Traces to FR-1.
                - Given I am signed in When I tap Apply Then the form opens
                ### US-2: See a decision
                As a customer, I want a decision, so that I can plan. Traces to FR-2.
                - Given I submitted When the engine approves Then I see the offer
                ## Open Questions
                - None
                """;
        ValidationReport report = validator.validate(stories(), md, "FR-1 ... FR-2 ...");
        assertThat(report.passed()).isTrue();
        assertThat(report.score()).isEqualTo(100);
    }

    @Test
    void missingGherkinSectionsAndUnknownTracesAreReported() {
        String md = """
                # Stories
                ## User Stories
                ### US-1: Apply
                As a customer, I want to apply, so that I can borrow. Traces to FR-9.
                """;
        ValidationReport report = validator.validate(stories(), md, "FR-1 FR-2");
        assertThat(report.passed()).isFalse();
        assertThat(report.issues()).extracting(ValidationIssue::message)
                .anyMatch(m -> m.contains("Missing sections: Open Questions"))
                .anyMatch(m -> m.contains("Given/When/Then") && m.contains("US-1"))
                .anyMatch(m -> m.contains("do not exist") && m.contains("FR-9"))
                .anyMatch(m -> m.contains("Not covered") && m.contains("FR-1"));
    }

    @Test
    void cardNumbersAndBadDiagramsAreErrors() {
        TaskDefinition map = new TaskDefinition("process-map", "Process map", "Analysis", "", true, null,
                List.of("To-Be Diagram"), List.of(), List.of("mermaid"), List.of(), List.of(), "", false);
        String md = "# Map\n## To-Be Diagram\n```mermaid\nboxes A to B\n```\nPaid with 4111 1111 1111 1111.\n";
        ValidationReport report = validator.validate(map, md, "");
        assertThat(report.errors()).extracting(ValidationIssue::rule).contains("Diagrams (Mermaid)", "No sensitive data");
    }

    @Test
    void maskingHidesCardsAndSsns() {
        SensitiveData.Masked m = SensitiveData.mask("card 4111-1111-1111-1111 and ssn 123-45-6789, order 1234567890123");
        assertThat(m.text()).contains("[CARD ****1111]").contains("[SSN ***-**-****]").contains("1234567890123");
        assertThat(m.total()).isEqualTo(2);
    }
}
