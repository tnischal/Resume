package dev.nischal.portfolio.supportagent.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "shipments")
@Getter @Setter @NoArgsConstructor
public class Shipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private String carrier;
    private String trackingNo;
    @Enumerated(EnumType.STRING)
    private Enums.ShipmentStatus status;
    @Enumerated(EnumType.STRING)
    private Enums.ProofOfDelivery proofOfDelivery = Enums.ProofOfDelivery.NONE;
    private Instant lastScanAt;
    private String lastScanLocation;
}
