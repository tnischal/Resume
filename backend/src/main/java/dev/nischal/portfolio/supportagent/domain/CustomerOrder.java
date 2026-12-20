package dev.nischal.portfolio.supportagent.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "orders")
@Getter @Setter @NoArgsConstructor
public class CustomerOrder {
    @Id
    private Long id;
    private Long customerId;
    private String item;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private Enums.OrderStatus status;
    private Instant createdAt;
    private int returnWindowDays = 30;
    private boolean refundEligible = true;
}
