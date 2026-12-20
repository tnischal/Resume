package dev.nischal.portfolio.project3.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** An immutable snapshot of an artifact, kept for version history and sign-off. */
@Entity
@Table(name = "p3_artifact_versions", indexes = @Index(columnList = "artifactId"))
@Getter @Setter @NoArgsConstructor
public class ArtifactVersion extends Project3Entity {
    private Long artifactId;
    private int version;
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String content;
    /** "Generated", "Edited by BA", "Approved"... */
    private String note;
    private Long runId;
}
