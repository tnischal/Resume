package dev.nischal.portfolio.supportagent.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Every Trust Score change is stored with a reason, so Help Desk can always see why a customer is red. */
@Entity
@Table(name = "trust_events")
@Getter @Setter @NoArgsConstructor
public class TrustEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long customerId;
    private int delta;
    private String reason;
    private int scoreAfter;
    private String actor;
    private Instant createdAt;
}
