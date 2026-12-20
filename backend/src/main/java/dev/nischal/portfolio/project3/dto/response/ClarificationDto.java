package dev.nischal.portfolio.project3.dto.response;

import dev.nischal.portfolio.project3.entity.enums.ClarificationStatus;

public record ClarificationDto(Long id, String question, String reason, String answer, ClarificationStatus status,
                               String taskKey, Long artifactId, Long runId) {
}
