package dev.nischal.portfolio.project3.dto.response;

/**
 * A researched company standards profile, for the BA to review and edit before saving.
 *
 * @param method "web search", "model knowledge" or "industry baseline (no LLM)"
 */
public record StandardsResult(String markdown, String method, String model, double costUsd) {
}
