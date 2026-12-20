package dev.nischal.portfolio.project1.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor
public class Payment extends TimestampedEntity {
    private Long orderId;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
    private String method;

    /** Money actually taken from the customer (captured, possibly partly refunded since). */
    @JsonIgnore
    public boolean isSettled() {
        return status == PaymentStatus.CAPTURED || status == PaymentStatus.PARTIALLY_REFUNDED;
    }
}
