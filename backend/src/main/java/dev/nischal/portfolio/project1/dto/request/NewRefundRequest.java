package dev.nischal.portfolio.project1.dto.request;

import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Data admin: add a refund to an order. */
public record NewRefundRequest(@NotNull Long orderId, @NotNull @DecimalMin("0.01") BigDecimal amount,
                               @NotNull RefundStatus status, @Size(max = 120) String reason, @Size(max = 40) String errorCode) {
}
