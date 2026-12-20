package dev.nischal.portfolio.project3.entity;

import dev.nischal.portfolio.project3.entity.enums.ClarificationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A question the agent asked the BA, before drafting (it paused the run) or as an open question in a finished artifact.
 * Answers are saved under the initiative, so later tasks reuse them.
 */
@Entity
@Table(name = "p3_clarifications", indexes = @Index(columnList = "initiativeId"))
@Getter @Setter @NoArgsConstructor
public class Clarification extends Project3Entity {
    private Long initiativeId;
    private Long runId;
    private Long artifactId;
    private String taskKey;
    @Column(length = 1000)
    private String question;
    @Column(length = 1000)
    private String reason;
    @Column(length = 4000)
    private String answer;
    @Enumerated(EnumType.STRING)
    private ClarificationStatus status = ClarificationStatus.OPEN;
}
