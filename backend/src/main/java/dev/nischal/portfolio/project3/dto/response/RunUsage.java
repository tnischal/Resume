package dev.nischal.portfolio.project3.dto.response;

public record RunUsage(String model, int llmCalls, long inputTokens, long outputTokens, double costUsd, long totalMs) {
}
