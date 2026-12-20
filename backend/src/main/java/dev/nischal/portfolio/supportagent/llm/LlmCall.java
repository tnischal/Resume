package dev.nischal.portfolio.supportagent.llm;

/** Everything about one LLM call, surfaced in the raw inspector. */
public record LlmCall(String model, String system, String prompt, String response,
                      long inputTokens, long outputTokens, long latencyMs, double costUsd) {
}
