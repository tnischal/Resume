package dev.nischal.portfolio.project1.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "customers")
@Getter @Setter @NoArgsConstructor
public class Customer extends TimestampedEntity {
    private String name;
    private String email;
    /** Short label shown in the playground persona picker, e.g. "Honest Hannah". */
    private String persona;
    private String personaHint;
    /** Persistent Customer Trust Score, 0..100. Internal only, never shown to the customer. */
    private int trustScore;
    private boolean flagged;
    private boolean vip;
    /** Purchase history from before the sandbox (summary only, so the playground tables stay small). */
    private int pastOrders12m;
    private int pastReturns12m;
    private int pastClaims30d;

    @JsonIgnore
    public String firstName() {
        return name == null ? "" : name.split(" ")[0];
    }

    @JsonIgnore
    public long accountAgeDays() {
        return Duration.between(getCreatedAt(), Instant.now()).toDays();
    }
}
