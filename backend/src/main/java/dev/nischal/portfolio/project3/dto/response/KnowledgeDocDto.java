package dev.nischal.portfolio.project3.dto.response;

import dev.nischal.portfolio.project3.entity.enums.DocKind;

import java.time.Instant;

public record KnowledgeDocDto(Long id, String title, DocKind kind, int chars, int chunkCount, String preview, Instant createdAt) {
}
