package dev.nischal.portfolio.project2.dto.rag;

/**
 * How far the verse index is.
 *
 * @param state        OFFLINE (no database or API key), INDEXING, READY or FAILED
 * @param indexed      verses searchable right now
 * @param processed    verses checked in the current run
 * @param vectorSearch how the search runs: Atlas Vector Search or in memory
 * @param message      a plain explanation when something needs attention, else {@code null}
 */
public record IndexStatus(State state, int indexed, int processed, String embeddingModel, String answerModel,
                          String vectorSearch, String message) {
    public enum State { OFFLINE, INDEXING, READY, FAILED }
}
