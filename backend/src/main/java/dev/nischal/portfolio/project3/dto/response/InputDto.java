package dev.nischal.portfolio.project3.dto.response;

import dev.nischal.portfolio.project3.entity.enums.InputKind;

import java.time.Instant;

public record InputDto(Long id, InputKind kind, String label, String content, int chars, String taskKey, Instant createdAt) {
}
