package dev.nischal.portfolio.project1.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Append-only record of every decision and data change, for compliance and debugging. */
@Entity
@Table(name = "audit_log")
@Getter @Setter @NoArgsConstructor
public class AuditLog extends TimestampedEntity {
    private String conversationId;
    private String actor;
    private String action;
    @Column(length = 2000)
    private String details;
}
