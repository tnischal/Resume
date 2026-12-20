package dev.nischal.portfolio.project3.entity;

import dev.nischal.portfolio.project3.entity.enums.ArtifactStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A deliverable (BRD, FRD, user stories...). The content is the latest version; older ones are in ArtifactVersion. */
@Entity
@Table(name = "p3_artifacts", indexes = @Index(columnList = "initiativeId"))
@Getter @Setter @NoArgsConstructor
public class Artifact extends Project3Entity {
    private Long initiativeId;
    private String taskKey;
    private String title;
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String content;
    private int version;
    @Enumerated(EnumType.STRING)
    private ArtifactStatus status = ArtifactStatus.DRAFT;
    /** Artifacts this one was built from, as comma-separated ids; a change to any of them makes this one STALE. */
    @Column(length = 1000)
    private String sourceArtifactIds = "";
    /** Validation report of the latest version, as JSON. */
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String validationJson;
    private Long lastRunId;
    private String staleReason;
    private Instant updatedAt;
}
