package dev.nischal.portfolio.supportagent.llm;

import java.util.Optional;

public interface LlmClient {
    /** True when an API key is configured and today's call budget isn't spent. */
    boolean available();

    String model();

    /** Returns empty on any failure (network, refusal, budget); callers fall back to rules/templates. */
    Optional<LlmCall> complete(String system, String userPrompt, int maxTokens);
}
