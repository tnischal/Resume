package dev.nischal.portfolio.project3.dto.response;

import java.time.Instant;

public record ArtifactVersionDto(int version, String note, Long runId, Instant createdAt, String content) {
}
