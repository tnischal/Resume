package dev.nischal.portfolio.project3.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InitiativeRequest(@NotBlank @Size(max = 160) String name, @Size(max = 2000) String description) {
}
