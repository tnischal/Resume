package dev.nischal.portfolio.project3.entity;

import dev.nischal.portfolio.project3.entity.enums.InputKind;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Evidence the BA gave the agent: typed notes, a transcribed recording, text read from an image, or a file. */
@Entity
@Table(name = "p3_inputs", indexes = @Index(columnList = "initiativeId"))
@Getter @Setter @NoArgsConstructor
public class InputItem extends Project3Entity {
    private Long initiativeId;
    @Enumerated(EnumType.STRING)
    private InputKind kind;
    private String label;
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String content;
    /** The task it was first given for, so the next task can tell where it came from. */
    private String taskKey;
    /** For a task field saved as evidence: the field's key, so the next task can pre-fill the same field. */
    private String fieldKey;
}
