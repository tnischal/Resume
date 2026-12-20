package dev.nischal.portfolio.project1.dto.request;

import jakarta.validation.constraints.NotNull;

/** Data admin: change an order or payment status (enum name). */
public record StatusChangeRequest(@NotNull String status) {
}
