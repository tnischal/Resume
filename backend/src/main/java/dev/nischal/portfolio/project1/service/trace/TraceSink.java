package dev.nischal.portfolio.project1.service.trace;

import dev.nischal.portfolio.project1.dto.TraceEvent;

/** Receives pipeline steps as they happen. The web layer streams them to the browser over SSE. */
@FunctionalInterface
public interface TraceSink {
    void emit(TraceEvent event);

    TraceSink NOOP = e -> { };
}
