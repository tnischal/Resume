package dev.nischal.portfolio.project1.dto.request;

import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Data admin: add an order, optionally with its payment and shipment. */
public record NewOrderRequest(@NotNull Long customerId, @NotBlank @Size(max = 80) String item,
                              @NotNull @DecimalMin("0.01") @DecimalMax("20000") BigDecimal amount,
                              @NotNull OrderStatus orderStatus, PaymentStatus paymentStatus,
                              ShipmentStatus shipmentStatus, ProofOfDelivery proofOfDelivery,
                              @Min(0) @Max(400) int daysAgo) {
}
