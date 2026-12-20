package dev.nischal.portfolio.project3.dto.response;

import java.util.List;

/** An artifact with its content, validation report and the open questions still waiting for the BA. */
public record ArtifactDto(ArtifactSummary summary, String content, ValidationReport validation,
                          List<ClarificationDto> openQuestions, Long lastRunId) {
}
