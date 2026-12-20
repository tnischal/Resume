package dev.nischal.portfolio.project3.dto.response;

import dev.nischal.portfolio.project3.entity.enums.ArtifactStatus;

import java.time.Instant;
import java.util.List;

public record ArtifactSummary(Long id, String taskKey, String taskName, String title, int version, ArtifactStatus status,
                              String staleReason, List<Long> sourceArtifactIds, Instant updatedAt) {
}
