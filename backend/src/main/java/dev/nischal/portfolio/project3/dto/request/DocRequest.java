package dev.nischal.portfolio.project3.dto.request;

import dev.nischal.portfolio.project3.entity.enums.DocKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A company document: policy, guardrails, template, standard, glossary or reference. Size is checked by the service. */
public record DocRequest(@NotBlank @Size(max = 160) String title, @NotNull DocKind kind, @NotBlank String content) {
}
