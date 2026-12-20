package dev.nischal.portfolio.supportagent.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "refunds")
@Getter @Setter @NoArgsConstructor
public class Refund {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private Enums.RefundStatus status;
    private String reason;
    /** Set when the refund provider call failed, e.g. REFUND_API_500. Signals a software bug. */
    private String errorCode;
    private Instant createdAt;
    private Instant updatedAt;
}
