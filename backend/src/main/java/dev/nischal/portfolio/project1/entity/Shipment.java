package dev.nischal.portfolio.project1.entity;

import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "shipments")
@Getter @Setter @NoArgsConstructor
public class Shipment extends BaseEntity {
    private Long orderId;
    private String carrier;
    private String trackingNo;
    @Enumerated(EnumType.STRING)
    private ShipmentStatus status;
    @Enumerated(EnumType.STRING)
    private ProofOfDelivery proofOfDelivery = ProofOfDelivery.NONE;
    private Instant lastScanAt;
    private String lastScanLocation;
}
