package dev.nischal.portfolio.project3.dto.response;

import java.time.Instant;

public record InitiativeDto(Long id, String name, String description, Instant createdAt) {
}
