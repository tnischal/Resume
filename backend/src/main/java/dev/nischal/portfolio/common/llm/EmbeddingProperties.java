package dev.nischal.portfolio.common.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Embedding settings ({@code app.embedding.*}). Uses the same API key as the LLM ({@link LlmProperties}).
 *
 * @param model           OpenAI embedding model id
 * @param dimensions      vector length; shorter vectors use less memory and storage for a small loss in accuracy
 * @param pricePerMillion USD per 1M input tokens, for the cost shown in the trace
 */
@ConfigurationProperties(prefix = "app.embedding")
public record EmbeddingProperties(String model, int dimensions, double pricePerMillion) {

    public double costUsd(long tokens) {
        return tokens * pricePerMillion / 1_000_000;
    }
}
