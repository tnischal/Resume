package dev.nischal.portfolio.project1.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Every Trust Score change is stored with a reason, so Help Desk can always see why a customer is red. */
@Entity
@Table(name = "trust_events")
@Getter @Setter @NoArgsConstructor
public class TrustEvent extends TimestampedEntity {
    private Long customerId;
    private int delta;
    private String reason;
    private int scoreAfter;
    private String actor;
}
