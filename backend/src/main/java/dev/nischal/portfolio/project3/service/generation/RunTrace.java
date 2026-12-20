package dev.nischal.portfolio.project3.service.generation;

import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmUsage;
import dev.nischal.portfolio.common.web.SseStreamer.EventSink;
import dev.nischal.portfolio.project3.dto.response.RunUsage;
import dev.nischal.portfolio.project3.dto.response.TraceStep;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects a run's steps, streams each one to the browser as it finishes, and totals LLM tokens and cost.
 * Not thread-safe: one trace belongs to one run on one thread.
 */
public final class RunTrace {

    /** Step kinds, used by the UI for colour. */
    public static final String SYSTEM = "system", RETRIEVAL = "retrieval", LLM = "llm", VALIDATION = "validation",
            HITL = "hitl", DB = "db";

    private final EventSink sink;
    private final List<TraceStep> steps;
    private final LlmUsage usage = new LlmUsage();
    private final long startedAt = System.currentTimeMillis();
    private long stepStart = System.currentTimeMillis();
    private int llmCalls;
    private String model;

    /** @param earlier steps from before the run paused for questions, kept so the saved trace is complete */
    public RunTrace(EventSink sink, List<TraceStep> earlier) {
        this.sink = sink;
        this.steps = new ArrayList<>(earlier);
    }

    /** Starts timing the next step. */
    public void begin() {
        stepStart = System.currentTimeMillis();
    }

    public TraceStep step(String kind, String title, String detail, Object data) {
        TraceStep s = new TraceStep(steps.size() + 1, title, detail, System.currentTimeMillis() - stepStart, kind, data);
        steps.add(s);
        sink.send("step", s);
        stepStart = System.currentTimeMillis();
        return s;
    }

    public LlmCall record(LlmCall call) {
        llmCalls++;
        model = call.model();
        return usage.add(call);
    }

    public List<TraceStep> steps() {
        return List.copyOf(steps);
    }

    public LlmUsage usage() {
        return usage;
    }

    public RunUsage summary(String fallbackModel) {
        return new RunUsage(model == null ? fallbackModel : model, llmCalls, usage.inputTokens(), usage.outputTokens(),
                usage.costUsd(), System.currentTimeMillis() - startedAt);
    }
}
