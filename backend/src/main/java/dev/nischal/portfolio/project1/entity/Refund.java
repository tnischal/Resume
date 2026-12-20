package dev.nischal.portfolio.project1.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "refunds")
@Getter @Setter @NoArgsConstructor
public class Refund extends TimestampedEntity {
    private Long orderId;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private RefundStatus status;
    private String reason;
    /** Set when the refund provider call failed, e.g. REFUND_API_500. Signals a software bug. */
    private String errorCode;
    private Instant updatedAt;

    /** Approved money that is on its way to, or already back with, the customer. */
    @JsonIgnore
    public boolean countsAsRefunded() {
        return status == RefundStatus.APPROVED || status == RefundStatus.PROCESSING || status == RefundStatus.COMPLETED;
    }
}
