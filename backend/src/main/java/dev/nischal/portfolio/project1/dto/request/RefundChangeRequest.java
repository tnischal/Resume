package dev.nischal.portfolio.project1.dto.request;

import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Data admin: change a refund status or error code. */
public record RefundChangeRequest(@NotNull RefundStatus status, @Size(max = 40) String errorCode) {
}
