package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.KnowledgeChunk;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {

    /** Company documents (workspace-wide) plus one initiative's own inputs and artifacts. */
    @Query("select c from KnowledgeChunk c where c.workspaceId = :ws and (c.initiativeId is null or c.initiativeId = :initiativeId)")
    List<KnowledgeChunk> searchable(@Param("ws") String workspaceId, @Param("initiativeId") Long initiativeId);

    void deleteBySourceTypeAndSourceId(ChunkSource sourceType, Long sourceId);

    void deleteByWorkspaceId(String workspaceId);
}
