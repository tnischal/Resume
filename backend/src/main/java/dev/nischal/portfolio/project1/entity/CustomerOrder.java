package dev.nischal.portfolio.project1.entity;

import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "orders")
@Getter @Setter @NoArgsConstructor
public class CustomerOrder implements Identifiable {
    /** Order numbers are business keys (e.g. #1042), so they are assigned, not generated. */
    @Id
    private Long id;
    private Long customerId;
    private String item;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private OrderStatus status;
    private Instant createdAt;
    private int returnWindowDays = 30;
    private boolean refundEligible = true;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
