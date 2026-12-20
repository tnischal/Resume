package dev.nischal.portfolio.supportagent.agent;

import dev.nischal.portfolio.supportagent.trace.TraceEvent;
import dev.nischal.portfolio.supportagent.trace.TraceSink;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Emits timeline steps with timing, and keeps a copy for replay. */
class StepRecorder {
    private final TraceSink sink;
    private final long delayMs;
    private final List<TraceEvent> events = new ArrayList<>();
    private long last = System.nanoTime();
    private int seq = 0;

    StepRecorder(TraceSink sink, long delayMs) {
        this.sink = sink;
        this.delayMs = delayMs;
    }

    void step(String stage, String title, String summary, String status, Object data) {
        long now = System.nanoTime();
        long ms = Math.max(0, (now - last) / 1_000_000);
        TraceEvent e = new TraceEvent(++seq, stage, title, summary, status, ms, data, Instant.now());
        events.add(e);
        sink.emit(e);
        if (delayMs > 0) {
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        last = System.nanoTime();
    }

    List<TraceEvent> events() {
        return events;
    }
}
