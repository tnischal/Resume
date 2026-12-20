package dev.nischal.portfolio.project1.dto.request;

import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Data admin: add a payment to an order (CAPTURED when status is omitted). */
public record NewPaymentRequest(@NotNull Long orderId, @NotNull @DecimalMin("0.01") BigDecimal amount, PaymentStatus status) {
}
