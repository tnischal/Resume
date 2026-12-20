package dev.nischal.portfolio.project3.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Base for every BA Copilot table: a generated id, the visitor's workspace, and the creation time.
 * Every query is scoped by {@code workspaceId}, so one visitor never sees another's work.
 */
@MappedSuperclass
@Getter @Setter
public abstract class Project3Entity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 36)
    private String workspaceId;

    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
