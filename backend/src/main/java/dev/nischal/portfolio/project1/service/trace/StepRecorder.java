package dev.nischal.portfolio.project1.service.trace;

import dev.nischal.portfolio.project1.dto.TraceEvent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Emits timeline steps with timing to a {@link TraceSink} and keeps a copy for the final result. */
public class StepRecorder {
    private final TraceSink sink;
    private final long delayMs;
    private final List<TraceEvent> events = new ArrayList<>();
    private long last = System.nanoTime();
    private int seq = 0;

    public StepRecorder(TraceSink sink, long delayMs) {
        this.sink = sink;
        this.delayMs = delayMs;
    }

    public void step(String stage, String title, String summary, StepStatus status, Object data) {
        long ms = Math.max(0, (System.nanoTime() - last) / 1_000_000);
        TraceEvent e = new TraceEvent(++seq, stage, title, summary, status.code(), ms, data, Instant.now());
        events.add(e);
        sink.emit(e);
        pause();
        last = System.nanoTime();
    }

    public List<TraceEvent> events() {
        return List.copyOf(events);
    }

    private void pause() {
        if (delayMs <= 0) return;
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
