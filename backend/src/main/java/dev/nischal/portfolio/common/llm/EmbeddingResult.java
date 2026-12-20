package dev.nischal.portfolio.common.llm;

import java.util.List;

/** Vectors for one batch of texts, plus what the call cost. */
public record EmbeddingResult(List<float[]> vectors, long tokens, double costUsd) {
}
