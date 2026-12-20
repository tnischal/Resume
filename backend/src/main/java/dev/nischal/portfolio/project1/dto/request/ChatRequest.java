package dev.nischal.portfolio.project1.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A customer chat message. Without a conversation id a new conversation starts. */
public record ChatRequest(@NotNull Long customerId, String conversationId,
                          @NotBlank @Size(max = 1000) String message) {
}
