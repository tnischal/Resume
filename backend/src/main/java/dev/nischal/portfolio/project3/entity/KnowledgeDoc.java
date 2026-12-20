package dev.nischal.portfolio.project3.entity;

import dev.nischal.portfolio.project3.entity.enums.DocKind;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A company document the BA uploaded: policy, guardrails, template, standard, glossary or reference. */
@Entity
@Table(name = "p3_documents", indexes = @Index(columnList = "workspaceId"))
@Getter @Setter @NoArgsConstructor
public class KnowledgeDoc extends Project3Entity {
    private String title;
    @Enumerated(EnumType.STRING)
    private DocKind kind;
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String content;
    private int chunkCount;
}
