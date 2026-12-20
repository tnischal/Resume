package dev.nischal.portfolio.common.llm;

import java.util.Optional;

/**
 * Port to a large language model. The agent depends on this interface only, so the provider
 * (OpenAI today) can be swapped without touching the pipeline.
 */
public interface LlmClient {
    /** True when an API key is configured and today's call budget isn't spent. */
    boolean available();

    /** Model id, or a label such as "none (rule-based)" when no LLM is configured. */
    String model();

    /** Returns empty on any failure (network, refusal, budget); callers fall back to rules/templates. */
    Optional<LlmCall> complete(String system, String userPrompt, int maxTokens);

    /**
     * Full request with images, web search or a model override. Providers without those features answer from the text
     * alone, so callers must not assume the extras were used.
     */
    default Optional<LlmCall> complete(LlmRequest request) {
        return complete(request.system(), request.prompt(), request.maxTokens());
    }
}
