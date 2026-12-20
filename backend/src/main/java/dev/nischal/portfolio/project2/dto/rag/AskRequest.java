package dev.nischal.portfolio.project2.dto.rag;

import jakarta.validation.constraints.NotBlank;

/** A reader's question, in any language. */
public record AskRequest(@NotBlank String question) {
}
