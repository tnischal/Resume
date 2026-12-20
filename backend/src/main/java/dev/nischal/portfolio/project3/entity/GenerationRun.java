package dev.nischal.portfolio.project3.entity;

import dev.nischal.portfolio.project3.entity.enums.RunStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One press of "Generate": the request, its status (it may wait for answers) and the full behind-the-scenes trace. */
@Entity
@Table(name = "p3_runs", indexes = @Index(columnList = "initiativeId"))
@Getter @Setter @NoArgsConstructor
public class GenerationRun extends Project3Entity {
    private Long initiativeId;
    private String taskKey;
    @Enumerated(EnumType.STRING)
    private RunStatus status = RunStatus.RUNNING;
    /** The request as JSON, so a paused run can resume exactly where it stopped. */
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String requestJson;
    /** Every step as JSON (prompts, retrieved passages, validation), for "how was this made". */
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String traceJson;
    private Long artifactId;
    private long inputTokens;
    private long outputTokens;
    private double costUsd;
}
