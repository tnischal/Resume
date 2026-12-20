package dev.nischal.portfolio.project1.dto.request;

import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Data admin: correct a shipment. Null fields are left unchanged. */
public record ShipmentChangeRequest(ShipmentStatus status, ProofOfDelivery proofOfDelivery,
                                    @Min(0) @Max(60) Integer lastScanDaysAgo) {
}
