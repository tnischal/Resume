package dev.nischal.portfolio.project3.service.generation.impl;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.common.web.SseStreamer.EventSink;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.ArtifactDao;
import dev.nischal.portfolio.project3.dao.InitiativeDao;
import dev.nischal.portfolio.project3.dao.ProfileDao;
import dev.nischal.portfolio.project3.dao.RunDao;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.catalog.TaskField;
import dev.nischal.portfolio.project3.dto.request.AnswersRequest;
import dev.nischal.portfolio.project3.dto.request.RunRequest;
import dev.nischal.portfolio.project3.dto.response.*;
import dev.nischal.portfolio.project3.entity.*;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import dev.nischal.portfolio.project3.entity.enums.InputKind;
import dev.nischal.portfolio.project3.entity.enums.RunStatus;
import dev.nischal.portfolio.project3.service.catalog.TaskCatalog;
import dev.nischal.portfolio.project3.service.generation.*;
import dev.nischal.portfolio.project3.service.generation.step.*;
import dev.nischal.portfolio.project3.service.generation.validation.ArtifactValidator;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeIndex;
import dev.nischal.portfolio.project3.service.support.Project3Mapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.*;

/** Orchestrates the steps; each step is its own class, so this reads as the pipeline itself. */
@Slf4j
@Service
public class GenerationServiceImpl implements GenerationService {

    private final TaskCatalog catalog;
    private final InitiativeDao initiatives;
    private final ArtifactDao artifacts;
    private final RunDao runs;
    private final ProfileDao profiles;
    private final RoleContextBuilder roles;
    private final ContextAssembler assembler;
    private final ReadinessChecker readiness;
    private final ArtifactDrafter drafter;
    private final ArtifactValidator validator;
    private final AiReviewer reviewer;
    private final OpenQuestionExtractor openQuestions;
    private final KnowledgeIndex index;
    private final LlmClient llm;
    private final Project3Mapper mapper;
    private final JsonMapper json;

    public GenerationServiceImpl(TaskCatalog catalog, InitiativeDao initiatives, ArtifactDao artifacts, RunDao runs,
                                 ProfileDao profiles, RoleContextBuilder roles, ContextAssembler assembler,
                                 ReadinessChecker readiness, ArtifactDrafter drafter, ArtifactValidator validator,
                                 AiReviewer reviewer, OpenQuestionExtractor openQuestions, KnowledgeIndex index,
                                 LlmClient llm, Project3Mapper mapper, JsonMapper json) {
        this.catalog = catalog;
        this.initiatives = initiatives;
        this.artifacts = artifacts;
        this.runs = runs;
        this.profiles = profiles;
        this.roles = roles;
        this.assembler = assembler;
        this.readiness = readiness;
        this.drafter = drafter;
        this.validator = validator;
        this.reviewer = reviewer;
        this.openQuestions = openQuestions;
        this.index = index;
        this.llm = llm;
        this.mapper = mapper;
        this.json = json;
    }

    @Override
    public RunResult start(WorkspaceId ws, Long initiativeId, RunRequest original, EventSink sink) {
        Initiative initiative = initiatives.require(ws, initiativeId);
        TaskDefinition task = catalog.require(original.taskKey());
        RunRequest request = original.regenerateArtifactId() == null ? original : original.withFields(withEarlierFields(initiativeId, original.fields()));
        for (TaskField f : task.fields()) {
            if (f.required() && isBlank(request.fields().get(f.key()))) {
                throw new IllegalArgumentException("\"" + f.label() + "\" is required for " + task.name() + ".");
            }
        }
        if (request.regenerateArtifactId() != null) {
            Artifact target = artifacts.require(ws, request.regenerateArtifactId());
            if (!target.getInitiativeId().equals(initiativeId) || !target.getTaskKey().equals(task.key())) {
                throw new IllegalArgumentException("That artifact belongs to another initiative or task.");
            }
        }
        profiles.touch(ws);
        rememberFields(ws, initiative, task, request);
        GenerationRun run = new GenerationRun();
        run.setWorkspaceId(ws.value());
        run.setInitiativeId(initiativeId);
        run.setTaskKey(task.key());
        run.setRequestJson(json.writeValueAsString(request));
        run = runs.save(run);
        return execute(ws, run, initiative, task, request, !request.skipQuestions(), new RunTrace(sink, List.of()));
    }

    @Override
    public RunResult resume(WorkspaceId ws, Long runId, AnswersRequest answers, EventSink sink) {
        GenerationRun run = runs.require(ws, runId);
        if (run.getStatus() != RunStatus.WAITING_FOR_INPUT) throw new BusinessRuleException("This run is not waiting for answers.");
        List<Clarification> questions = initiatives.clarificationsOfRun(runId);
        initiatives.saveClarifications(ClarificationAnswers.apply(questions, answers.answers()));
        RunRequest request = json.readValue(run.getRequestJson(), RunRequest.class);
        List<TraceStep> earlier = run.getTraceJson() == null ? List.of()
                : json.readValue(run.getTraceJson(), new TypeReference<List<TraceStep>>() { });
        run.setStatus(RunStatus.RUNNING);
        runs.save(run);
        RunTrace trace = new RunTrace(sink, earlier);
        long answered = questions.stream().filter(q -> q.getAnswer() != null).count();
        trace.step(RunTrace.HITL, "BA answered " + answered + " of " + questions.size() + " questions",
                "Answers are saved under the initiative and reused by every later task. Skipped ones become open questions.",
                questions.stream().map(mapper::clarification).toList());
        return execute(ws, run, initiatives.require(ws, run.getInitiativeId()), catalog.require(run.getTaskKey()), request, false, trace);
    }

    @Override
    public RunView run(WorkspaceId ws, Long runId) {
        GenerationRun run = runs.require(ws, runId);
        List<TraceStep> steps = run.getTraceJson() == null ? List.of()
                : json.readValue(run.getTraceJson(), new TypeReference<List<TraceStep>>() { });
        return new RunView(run.getId(), run.getTaskKey(), run.getStatus(), run.getArtifactId(), steps,
                run.getInputTokens(), run.getOutputTokens(), run.getCostUsd());
    }

    // ------------------------------------------------------------------ the pipeline

    private RunResult execute(WorkspaceId ws, GenerationRun run, Initiative initiative, TaskDefinition task,
                              RunRequest request, boolean askQuestions, RunTrace trace) {
        try {
            trace.begin();
            trace.step(RunTrace.SYSTEM, "Task: " + task.name(),
                    task.sections().size() + " sections, rules: " + (task.rules().isEmpty() ? "standard" : String.join(", ", task.rules()))
                            + (task.buildsOn().isEmpty() ? "" : ". Builds on: " + String.join(", ", task.buildsOn())), task);

            RoleContext role = roles.build(ws);
            trace.step(RunTrace.SYSTEM, "Role & company context",
                    role.baName() + " · " + role.level() + " · " + role.company() + ". " + role.level().guidance()
                            + (role.guardrailDocIds().isEmpty() ? " No guardrail documents." : " " + role.guardrailDocIds().size() + " guardrail document(s) applied in full."),
                    role.traceView());

            AssembledContext context = assembler.assemble(ws, initiative, task, request, role);
            trace.step(RunTrace.DB, "Initiative memory",
                    context.included().size() + " source(s) from earlier work: artifacts, inputs and your answers. "
                            + context.text().length() + " characters of context.", context.included());
            trace.step(RunTrace.RETRIEVAL, "Retrieve company knowledge",
                    context.retrieved().size() + " passage(s) by " + context.retrievalMethod() + ".", context.retrieved());
            if (context.maskedItems() > 0) {
                trace.step(RunTrace.SYSTEM, "Sensitive data masked", context.maskedItems()
                        + " card or ID number(s) were masked before anything was sent to the model.", Map.of("masked", context.maskedItems()));
            }

            List<String> assumptions = List.of();
            if (askQuestions) {
                ReadinessChecker.Readiness ready = readiness.check(task, context);
                ready.call().ifPresent(trace::record);
                assumptions = ready.assumptions();
                if (!ready.questions().isEmpty()) return pause(ws, run, task, ready, trace);
                trace.step(RunTrace.HITL, "Readiness check: enough to start",
                        ready.call().isPresent() ? "No blocking questions. " + assumptions.size() + " assumption(s) noted."
                                : "Skipped: no LLM configured.", ready.call().map(LlmCall::traceView).orElse(null));
            }

            String title = shortName(task) + " · " + initiative.getName();
            ArtifactDrafter.Draft draft = drafter.draft(task, role, context, title);
            draft.call().ifPresent(trace::record);
            trace.step(RunTrace.LLM, "Draft (" + draft.method() + ")", draft.markdown().length() + " characters written.",
                    draft.call().map(LlmCall::traceView).orElse(Map.of("template", draft.markdown())));

            ValidationReport report = validator.validate(task, draft.markdown(), context.upstream());
            trace.step(RunTrace.VALIDATION, "Validate with rules", summary(report), report);
            AiReviewer.Review review = reviewer.review(task, role, context, draft.markdown());
            review.call().ifPresent(trace::record);
            if (review.call().isPresent()) {
                trace.step(RunTrace.VALIDATION, "AI review against guardrails & policies",
                        review.issues().isEmpty() ? "No issues found." : review.issues().size() + " issue(s) found.",
                        Map.of("issues", review.issues(), "call", review.call().get().traceView()));
            }

            List<String> toFix = new ArrayList<>();
            report.errors().forEach(i -> toFix.add(i.message()));
            review.issues().forEach(i -> toFix.add(i.severity() + ": " + i.message()));
            String markdown = draft.markdown();
            if (!toFix.isEmpty() && !"template (no LLM)".equals(draft.method())) {
                Optional<ArtifactDrafter.Draft> revised = drafter.revise(task, role, context, title, markdown, toFix);
                if (revised.isPresent()) {
                    revised.get().call().ifPresent(trace::record);
                    markdown = revised.get().markdown();
                    trace.step(RunTrace.LLM, "Revise to fix " + toFix.size() + " issue(s)", "The draft was rewritten once with the issues listed.",
                            revised.get().call().map(LlmCall::traceView).orElse(null));
                    report = validator.validate(task, markdown, context.upstream());
                    AiReviewer.Review second = reviewer.review(task, role, context, markdown);
                    second.call().ifPresent(trace::record);
                    review = second;
                    trace.step(RunTrace.VALIDATION, "Re-validate the revision", summary(report)
                            + (second.call().isPresent() ? " AI review: " + second.issues().size() + " issue(s)." : ""), report);
                }
            }
            if (review.call().isPresent()) report = report.plus(review.issues(), "AI review");

            Artifact artifact = save(ws, run, initiative, task, request, context, title, markdown, report, trace);
            run.setStatus(RunStatus.COMPLETED);
            run.setArtifactId(artifact.getId());
            finish(run, trace);
            List<Clarification> open = initiatives.openQuestionsOf(artifact.getId());
            return new RunResult(RunResult.Status.COMPLETED, run.getId(), List.of(), assumptions,
                    mapper.artifact(artifact, open), trace.summary(llm.model()));
        } catch (RuntimeException e) {
            run.setStatus(RunStatus.FAILED);
            finish(run, trace);
            throw e;
        }
    }

    private RunResult pause(WorkspaceId ws, GenerationRun run, TaskDefinition task, ReadinessChecker.Readiness ready, RunTrace trace) {
        List<Clarification> questions = new ArrayList<>();
        for (ReadinessChecker.Question q : ready.questions()) {
            Clarification c = new Clarification();
            c.setWorkspaceId(ws.value());
            c.setInitiativeId(run.getInitiativeId());
            c.setRunId(run.getId());
            c.setTaskKey(task.key());
            c.setQuestion(q.question());
            c.setReason(q.why());
            questions.add(c);
        }
        List<ClarificationDto> saved = initiatives.saveClarifications(questions).stream().map(mapper::clarification).toList();
        trace.step(RunTrace.HITL, "Paused: " + saved.size() + " question(s) for the BA",
                "Essential facts are missing, so the agent asks instead of guessing. Answer them, or skip to draft with open questions.",
                Map.of("questions", saved, "assumptions", ready.assumptions(), "call", ready.call().map(LlmCall::traceView).orElse(Map.of())));
        run.setStatus(RunStatus.WAITING_FOR_INPUT);
        finish(run, trace);
        return new RunResult(RunResult.Status.NEEDS_INPUT, run.getId(), saved, ready.assumptions(), null, trace.summary(llm.model()));
    }

    private Artifact save(WorkspaceId ws, GenerationRun run, Initiative initiative, TaskDefinition task, RunRequest request,
                          AssembledContext context, String title, String markdown, ValidationReport report, RunTrace trace) {
        Artifact artifact;
        if (request.regenerateArtifactId() != null) {
            artifact = artifacts.require(ws, request.regenerateArtifactId());
        } else {
            artifact = new Artifact();
            artifact.setWorkspaceId(ws.value());
            artifact.setInitiativeId(initiative.getId());
            artifact.setTaskKey(task.key());
        }
        artifact.setTitle(title);
        artifact.setSourceArtifactIds(String.join(",", context.sourceArtifactIds().stream().map(String::valueOf).toList()));
        artifact.setValidationJson(mapper.toJson(report));
        if (artifact.getId() == null) artifact = artifacts.save(artifact);
        List<Artifact> stale = artifacts.saveVersion(artifact, markdown,
                request.regenerateArtifactId() == null ? "Generated" : "Regenerated", run.getId());
        index.index(ws, initiative.getId(), ChunkSource.ARTIFACT, artifact.getId(), title, markdown);

        initiatives.dropOpenQuestions(artifact.getId());
        List<Clarification> questions = new ArrayList<>();
        for (String q : openQuestions.extract(markdown)) {
            Clarification c = new Clarification();
            c.setWorkspaceId(ws.value());
            c.setInitiativeId(initiative.getId());
            c.setArtifactId(artifact.getId());
            c.setRunId(run.getId());
            c.setTaskKey(task.key());
            c.setQuestion(q.length() > 1000 ? q.substring(0, 1000) : q);
            questions.add(c);
        }
        initiatives.saveClarifications(questions);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("artifactId", artifact.getId());
        data.put("version", artifact.getVersion());
        data.put("builtFrom", context.sourceArtifactIds());
        data.put("openQuestions", questions.size());
        data.put("markedStale", stale.stream().map(Artifact::getTitle).toList());
        trace.step(RunTrace.DB, "Saved " + shortName(task) + " v" + artifact.getVersion(),
                questions.size() + " open question(s) to answer." + (stale.isEmpty() ? "" : " " + stale.size()
                        + " artifact(s) built from the old version are now marked stale."), data);
        return artifact;
    }

    /** Task fields are saved as evidence too, so the next task can reuse them without retyping. */
    private void rememberFields(WorkspaceId ws, Initiative initiative, TaskDefinition task, RunRequest request) {
        Map<String, String> latest = new HashMap<>();
        initiatives.inputs(initiative.getId()).stream().filter(i -> i.getKind() == InputKind.FIELD && i.getFieldKey() != null)
                .forEach(i -> latest.put(i.getFieldKey(), i.getContent()));
        for (TaskField f : task.fields()) {
            String value = request.fields().get(f.key());
            if (isBlank(value) || value.strip().equals(latest.get(f.key()))) continue;
            InputItem item = new InputItem();
            item.setWorkspaceId(ws.value());
            item.setInitiativeId(initiative.getId());
            item.setKind(InputKind.FIELD);
            item.setLabel(f.label());
            item.setFieldKey(f.key());
            item.setContent(value.strip());
            item.setTaskKey(task.key());
            initiatives.saveInput(item);
        }
    }

    /** A regeneration reuses the field values the BA gave before, unless the request brings new ones. */
    private Map<String, String> withEarlierFields(Long initiativeId, Map<String, String> given) {
        Map<String, String> merged = new HashMap<>();
        initiatives.inputs(initiativeId).stream().filter(i -> i.getKind() == InputKind.FIELD && i.getFieldKey() != null)
                .forEach(i -> merged.put(i.getFieldKey(), i.getContent()));
        given.forEach((k, v) -> { if (!isBlank(v)) merged.put(k, v); });
        return merged;
    }

    private void finish(GenerationRun run, RunTrace trace) {
        run.setTraceJson(json.writeValueAsString(trace.steps()));
        run.setInputTokens(trace.usage().inputTokens());
        run.setOutputTokens(trace.usage().outputTokens());
        run.setCostUsd(trace.usage().costUsd());
        runs.save(run);
    }

    private static String summary(ValidationReport r) {
        long errors = r.errors().size();
        long warnings = r.issues().stream().filter(i -> i.severity() == ValidationIssue.Severity.WARNING).count();
        return r.checks().size() + " checks: " + errors + " error(s), " + warnings + " warning(s). Score " + r.score() + "/100.";
    }

    private static String shortName(TaskDefinition task) {
        int paren = task.name().indexOf(" (");
        return paren > 0 ? task.name().substring(0, paren) : task.name();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
