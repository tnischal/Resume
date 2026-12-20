package dev.nischal.portfolio.project1.entity;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Entity with a creation time, filled in on insert unless the caller set one (e.g. seeded history). */
@MappedSuperclass
@Getter @Setter
public abstract class TimestampedEntity extends BaseEntity {
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
