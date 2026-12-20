package dev.nischal.portfolio.common.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * LLM settings ({@code app.llm.*}). The API key comes from the environment or the git-ignored
 * {@code .env} file ({@code OPENAI_API_KEY}); it is never committed.
 *
 * @param enabled               master switch; false forces rule-based replies even with a key
 * @param apiKey                OpenAI API key, blank = LLM off
 * @param model                 model id (default: cheapest current text model)
 * @param baseUrl               API base URL (override for proxies or a local mock)
 * @param inputPricePerMillion  USD per 1M input tokens, for the cost shown in the trace
 * @param outputPricePerMillion USD per 1M output tokens
 * @param dailyCallCap          hard cap on calls per day, protects the bill on a public site
 * @param timeoutSeconds        how long to wait for one answer (long documents take a while)
 */
@ConfigurationProperties(prefix = "app.llm")
public record LlmProperties(boolean enabled, String apiKey, String model, String baseUrl,
                            double inputPricePerMillion, double outputPricePerMillion, int dailyCallCap,
                            int timeoutSeconds) {

    public LlmProperties {
        if (timeoutSeconds <= 0) timeoutSeconds = 45;
    }

    public boolean hasKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    public double costUsd(long inputTokens, long outputTokens) {
        return inputTokens * inputPricePerMillion / 1_000_000 + outputTokens * outputPricePerMillion / 1_000_000;
    }
}
