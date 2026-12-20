package dev.nischal.portfolio.supportagent.trace;

/** Receives pipeline steps as they happen. The web layer streams them to the browser over SSE. */
@FunctionalInterface
public interface TraceSink {
    void emit(TraceEvent event);

    TraceSink NOOP = e -> { };
}
