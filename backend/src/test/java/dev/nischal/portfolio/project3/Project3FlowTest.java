package dev.nischal.portfolio.project3;

import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.common.llm.LlmRequest;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.request.AnswersRequest;
import dev.nischal.portfolio.project3.dto.request.ArtifactEditRequest;
import dev.nischal.portfolio.project3.dto.request.RunRequest;
import dev.nischal.portfolio.project3.dto.response.*;
import dev.nischal.portfolio.project3.entity.enums.ArtifactStatus;
import dev.nischal.portfolio.project3.service.artifact.ArtifactService;
import dev.nischal.portfolio.project3.service.catalog.TaskCatalog;
import dev.nischal.portfolio.project3.service.generation.GenerationService;
import dev.nischal.portfolio.project3.service.initiative.InitiativeService;
import dev.nischal.portfolio.project3.service.sample.SampleWorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** End to end through the services with a scripted LLM: questions, resume, cross-task memory, stale artifacts. */
@SpringBootTest(properties = {"app.llm.api-key=", "app.traffic.enabled=false"})
class Project3FlowTest {

    @MockitoBean LlmClient llm;
    @Autowired SampleWorkspaceService sample;
    @Autowired GenerationService generation;
    @Autowired InitiativeService initiatives;
    @Autowired ArtifactService artifacts;
    @Autowired TaskCatalog catalog;

    private final WorkspaceId ws = new WorkspaceId(UUID.randomUUID().toString());
    private final List<String> events = new ArrayList<>();
    private boolean askQuestion;

    @BeforeEach
    void scriptTheModel() {
        when(llm.available()).thenReturn(true);
        when(llm.model()).thenReturn("test-model");
        when(llm.complete(anyString(), anyString(), anyInt())).thenAnswer(inv -> reply(inv.getArgument(0), inv.getArgument(1)));
        when(llm.complete(any(LlmRequest.class))).thenAnswer(inv -> {
            LlmRequest r = inv.getArgument(0);
            return reply(r.system(), r.prompt());
        });
    }

    private Optional<LlmCall> reply(String system, String prompt) {
        String text;
        if (system.startsWith("You decide whether")) {
            text = askQuestion ? "{\"ready\": false, \"questions\": [{\"question\": \"Which decision engine vendor?\", \"why\": \"integration\"}], \"assumptions\": [\"Mobile only\"]}"
                    : "{\"ready\": true, \"questions\": [], \"assumptions\": []}";
        } else if (system.contains("meticulous senior business analyst")) {
            text = "{\"issues\": []}";
        } else {
            String key = prompt.contains("Functional Requirements Document") ? "frd" : "brd";
            text = document(catalog.require(key), prompt);
        }
        return Optional.of(new LlmCall("test-model", system, prompt, text, 100, 200, 5, 0.0001));
    }

    /** A document with every section of the task, IDs, a table, and a trace to BR-1 when building an FRD. */
    private static String document(TaskDefinition task, String prompt) {
        StringBuilder sb = new StringBuilder("# Doc\n\n");
        for (String s : task.sections()) {
            sb.append("## ").append(s).append("\n\n");
            if (s.equals("Open Questions")) sb.append("- Who approves the rate sheet?\n\n");
            else sb.append("| ID | Text | Traces |\n|---|---|---|\n| ").append(task.idPrefix()).append("1 | Content for ").append(s)
                    .append(" | ").append(prompt.contains("BR-1") && !task.idPrefix().equals("BR-") ? "BR-1" : "-").append(" |\n\n");
        }
        return sb.toString();
    }

    @Test
    void asksFirstThenDraftsThenReusesTheBrdForTheFrdAndFlagsStaleness() {
        InitiativeDto initiative = sample.load(ws);
        InitiativeDetail detail = initiatives.detail(ws, initiative.id());
        List<Long> inputIds = detail.inputs().stream().map(InputDto::id).toList();

        askQuestion = true;
        RunResult paused = generation.start(ws, initiative.id(), new RunRequest("brd",
                Map.of("goal", "Digital loan applications", "stakeholders", "Priya, Marcus, Dana"),
                List.of(), inputIds, true, null, false, ""), (e, d) -> events.add(e));
        assertThat(paused.status()).isEqualTo(RunResult.Status.NEEDS_INPUT);
        assertThat(paused.questions()).singleElement().extracting(ClarificationDto::question).isEqualTo("Which decision engine vendor?");

        RunResult brd = generation.resume(ws, paused.runId(),
                new AnswersRequest(Map.of(paused.questions().getFirst().id(), "Vendor X decision engine")), (e, d) -> events.add(e));
        assertThat(brd.status()).isEqualTo(RunResult.Status.COMPLETED);
        assertThat(brd.artifact().validation().passed()).isTrue();
        assertThat(brd.artifact().content()).contains("BR-1");
        assertThat(brd.artifact().openQuestions()).extracting(ClarificationDto::question).containsExactly("Who approves the rate sheet?");
        assertThat(events).contains("step");

        askQuestion = false;
        TaskContextView ctx = initiatives.context(ws, initiative.id(), "frd");
        assertThat(ctx.suggestedArtifactIds()).containsExactly(brd.artifact().summary().id());
        assertThat(ctx.answeredQuestions()).isEqualTo(1);
        assertThat(ctx.previousFields()).containsEntry("goal", "Digital loan applications");

        RunResult frd = generation.start(ws, initiative.id(), new RunRequest("frd", Map.of("system", "Mobile app"),
                ctx.suggestedArtifactIds(), List.of(), true, null, true, ""), (e, d) -> { });
        assertThat(frd.status()).isEqualTo(RunResult.Status.COMPLETED);
        assertThat(frd.artifact().summary().sourceArtifactIds()).containsExactly(brd.artifact().summary().id());
        assertThat(frd.artifact().validation().issues()).extracting(ValidationIssue::rule).contains("Traceability");
        RunView trace = generation.run(ws, frd.runId());
        assertThat(trace.steps()).extracting(TraceStep::title).anyMatch(t -> t.startsWith("Saved FRD") || t.startsWith("Saved Functional"));

        artifacts.edit(ws, brd.artifact().summary().id(), new ArtifactEditRequest(brd.artifact().content() + "\nEdited.", "tweak"));
        ArtifactDto staleFrd = artifacts.get(ws, frd.artifact().summary().id());
        assertThat(staleFrd.summary().status()).isEqualTo(ArtifactStatus.STALE);
        assertThat(artifacts.versions(ws, brd.artifact().summary().id())).hasSize(2);
    }

    @Test
    void withoutAnLlmItStillProducesATemplateDraft() {
        when(llm.available()).thenReturn(false);
        when(llm.complete(any(LlmRequest.class))).thenReturn(Optional.empty());
        InitiativeDto initiative = sample.load(ws);
        RunResult result = generation.start(ws, initiative.id(), new RunRequest("user-stories", Map.of("feature", "Loan application"),
                List.of(), List.of(), true, null, false, ""), (e, d) -> { });
        assertThat(result.status()).isEqualTo(RunResult.Status.COMPLETED);
        assertThat(result.artifact().content()).contains("## User Stories").contains("Template draft");
    }

    @Test
    void catalogCoversEveryPhaseAndTheCoreTasks() {
        assertThat(catalog.all()).hasSizeGreaterThan(40);
        assertThat(catalog.all()).filteredOn(TaskDefinition::core).extracting(TaskDefinition::key)
                .containsExactlyInAnyOrder("brd", "frd", "user-stories", "process-map", "uat-cases");
    }
}
