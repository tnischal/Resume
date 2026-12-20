package dev.nischal.portfolio.project3.dao;

import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.entity.KnowledgeChunk;
import dev.nischal.portfolio.project3.entity.KnowledgeDoc;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import dev.nischal.portfolio.project3.entity.enums.DocKind;
import dev.nischal.portfolio.project3.repo.KnowledgeChunkRepository;
import dev.nischal.portfolio.project3.repo.KnowledgeDocRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Company documents and the searchable chunks of everything (documents, inputs, artifacts). */
@Repository
public class KnowledgeDao {

    private final KnowledgeDocRepository docs;
    private final KnowledgeChunkRepository chunks;

    public KnowledgeDao(KnowledgeDocRepository docs, KnowledgeChunkRepository chunks) {
        this.docs = docs;
        this.chunks = chunks;
    }

    @Transactional
    public KnowledgeDoc saveDoc(KnowledgeDoc doc) {
        return docs.save(doc);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDoc> docs(WorkspaceId ws) {
        return docs.findByWorkspaceIdOrderByIdAsc(ws.value());
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDoc> docs(WorkspaceId ws, DocKind kind) {
        return docs.findByWorkspaceIdAndKindOrderByIdAsc(ws.value(), kind);
    }

    @Transactional(readOnly = true)
    public long countDocs(WorkspaceId ws) {
        return docs.countByWorkspaceId(ws.value());
    }

    @Transactional(readOnly = true)
    public KnowledgeDoc requireDoc(WorkspaceId ws, Long id) {
        return docs.findByIdAndWorkspaceId(id, ws.value()).orElseThrow(() -> new NotFoundException("Document", id));
    }

    @Transactional
    public void deleteDoc(KnowledgeDoc doc) {
        chunks.deleteBySourceTypeAndSourceId(ChunkSource.DOCUMENT, doc.getId());
        docs.delete(doc);
    }

    /** Replaces the chunks of one source (a document, input or artifact) with new ones. */
    @Transactional
    public void replaceChunks(ChunkSource source, Long sourceId, List<KnowledgeChunk> fresh) {
        chunks.deleteBySourceTypeAndSourceId(source, sourceId);
        chunks.saveAll(fresh);
    }

    @Transactional
    public void deleteChunks(ChunkSource source, Long sourceId) {
        chunks.deleteBySourceTypeAndSourceId(source, sourceId);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeChunk> searchable(WorkspaceId ws, Long initiativeId) {
        return chunks.searchable(ws.value(), initiativeId);
    }
}
