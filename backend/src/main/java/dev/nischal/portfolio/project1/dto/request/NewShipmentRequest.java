package dev.nischal.portfolio.project1.dto.request;

import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Data admin: add a shipment to an order. */
public record NewShipmentRequest(@NotNull Long orderId, @NotNull ShipmentStatus status, ProofOfDelivery proofOfDelivery,
                                 @Size(max = 20) String carrier) {
}
