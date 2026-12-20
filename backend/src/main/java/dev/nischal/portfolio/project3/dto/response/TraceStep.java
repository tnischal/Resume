package dev.nischal.portfolio.project3.dto.response;

/**
 * One step of a run, streamed live and saved with the run.
 *
 * @param kind system, retrieval, llm, validation, hitl or db; the UI colours steps by kind
 * @param data the raw details: prompts, passages, JSON, issues
 */
public record TraceStep(int id, String title, String detail, long ms, String kind, Object data) {
}
