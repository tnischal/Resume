package dev.nischal.portfolio.project3.entity;

import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A searchable passage. Company documents are workspace-wide ({@code initiativeId} null); inputs and artifacts belong
 * to one initiative, which gives every initiative its own retrieval memory.
 */
@Entity
@Table(name = "p3_chunks", indexes = {@Index(columnList = "workspaceId"), @Index(columnList = "sourceType,sourceId")})
@Getter @Setter @NoArgsConstructor
public class KnowledgeChunk extends Project3Entity {
    private Long initiativeId;
    @Enumerated(EnumType.STRING)
    private ChunkSource sourceType;
    private Long sourceId;
    private String sourceTitle;
    @Column(length = 4000)
    private String text;
    /** Unit-length embedding as little-endian floats; null when no embedding model was available. */
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(length = 16_384)
    private byte[] vector;
    /** Embedding model and size the vector belongs to. */
    private String vectorSpace;
}
