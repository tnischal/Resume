package dev.nischal.portfolio.project3.dto.response;

import dev.nischal.portfolio.project3.entity.enums.RunStatus;

import java.util.List;

/** A saved run with its full trace: "how was this artifact made". */
public record RunView(Long runId, String taskKey, RunStatus status, Long artifactId, List<TraceStep> steps,
                      long inputTokens, long outputTokens, double costUsd) {
}
