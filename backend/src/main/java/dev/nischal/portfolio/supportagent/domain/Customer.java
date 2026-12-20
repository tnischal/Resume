package dev.nischal.portfolio.supportagent.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "customers")
@Getter @Setter @NoArgsConstructor
public class Customer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;
    /** Short label shown in the playground persona picker, e.g. "Honest Hannah". */
    private String persona;
    private String personaHint;
    private Instant createdAt;
    /** Persistent Customer Trust Score, 0..100. Internal only, never shown to the customer. */
    private int trustScore;
    private boolean flagged;
    private boolean vip;
    /** Purchase history from before the sandbox (summary only, so the playground tables stay small). */
    private int pastOrders12m;
    private int pastReturns12m;
    private int pastClaims30d;
}
