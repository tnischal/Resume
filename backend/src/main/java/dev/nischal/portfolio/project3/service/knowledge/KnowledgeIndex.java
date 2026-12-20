package dev.nischal.portfolio.project3.service.knowledge;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;

import java.util.List;
import java.util.function.Predicate;

/**
 * Retrieval over everything the BA has given the agent: company documents (whole workspace) and each initiative's own
 * inputs and artifacts. Semantic when an embedding model is available, keyword otherwise.
 */
public interface KnowledgeIndex {

    /** @param method how the search ran, for the trace */
    record SearchResult(List<Passage> passages, String method) {
    }

    /** Chunks and indexes one source, replacing what was indexed for it before. Returns the number of chunks. */
    int index(WorkspaceId ws, Long initiativeId, ChunkSource source, Long sourceId, String title, String text);

    void remove(ChunkSource source, Long sourceId);

    /**
     * The best {@code k} passages for the query among company documents and the initiative's sources.
     *
     * @param keep filter applied before ranking (e.g. leave out sources already sent in full)
     */
    SearchResult search(WorkspaceId ws, Long initiativeId, String query, int k, Predicate<Passage> keep);
}
