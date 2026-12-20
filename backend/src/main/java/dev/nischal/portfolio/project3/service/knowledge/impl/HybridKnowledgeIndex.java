package dev.nischal.portfolio.project3.service.knowledge.impl;

import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.common.llm.EmbeddingClient;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.KnowledgeDao;
import dev.nischal.portfolio.project3.entity.KnowledgeChunk;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeIndex;
import dev.nischal.portfolio.project3.service.knowledge.Passage;
import dev.nischal.portfolio.project3.service.knowledge.TextChunker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Hybrid retrieval: 70% cosine similarity of embeddings (the same OpenAI embedding model as Project 2) and 30% keyword
 * overlap, so exact terms like "KYC" or "FR-12" still count. Without an API key, or for chunks embedded in another
 * vector space, it falls back to keywords alone. Chunks live in the database; a workspace holds a few hundred at most,
 * so an exact scan is fast and needs no vector database.
 */
@Slf4j
@Component
public class HybridKnowledgeIndex implements KnowledgeIndex {

    private static final double SEMANTIC_WEIGHT = 0.7;
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}\\-]+");
    private static final Set<String> STOP = Set.of("the", "and", "for", "with", "that", "this", "from", "are", "was",
            "will", "shall", "must", "have", "has", "not", "but", "all", "any", "can", "our", "their", "into", "what", "when");

    private final KnowledgeDao dao;
    private final TextChunker chunker;
    private final EmbeddingClient embeddings;

    public HybridKnowledgeIndex(KnowledgeDao dao, TextChunker chunker, EmbeddingClient embeddings) {
        this.dao = dao;
        this.chunker = chunker;
        this.embeddings = embeddings;
    }

    @Override
    public int index(WorkspaceId ws, Long initiativeId, ChunkSource source, Long sourceId, String title, String text) {
        List<String> pieces = chunker.split(text);
        List<float[]> vectors = embed(pieces);
        List<KnowledgeChunk> chunks = new ArrayList<>(pieces.size());
        for (int i = 0; i < pieces.size(); i++) {
            KnowledgeChunk c = new KnowledgeChunk();
            c.setWorkspaceId(ws.value());
            c.setInitiativeId(initiativeId);
            c.setSourceType(source);
            c.setSourceId(sourceId);
            c.setSourceTitle(title);
            c.setText(pieces.get(i));
            if (vectors != null) {
                c.setVector(toBytes(vectors.get(i)));
                c.setVectorSpace(embeddings.space());
            }
            chunks.add(c);
        }
        dao.replaceChunks(source, sourceId, chunks);
        return chunks.size();
    }

    @Override
    public void remove(ChunkSource source, Long sourceId) {
        dao.deleteChunks(source, sourceId);
    }

    @Override
    public SearchResult search(WorkspaceId ws, Long initiativeId, String query, int k, Predicate<Passage> keep) {
        List<KnowledgeChunk> chunks = dao.searchable(ws, initiativeId);
        if (chunks.isEmpty() || query == null || query.isBlank()) return new SearchResult(List.of(), "nothing to search");
        float[] q = chunks.stream().anyMatch(c -> c.getVector() != null) ? embedQuery(query) : null;
        String space = q == null ? null : embeddings.space();
        Set<String> queryTerms = terms(query);
        boolean semantic = false;
        List<Passage> scored = new ArrayList<>();
        for (KnowledgeChunk c : chunks) {
            double keyword = keywordScore(queryTerms, c.getText() + " " + c.getSourceTitle());
            double score = keyword;
            if (q != null && c.getVector() != null && space.equals(c.getVectorSpace())) {
                score = SEMANTIC_WEIGHT * Math.max(0, dot(q, fromBytes(c.getVector()))) + (1 - SEMANTIC_WEIGHT) * keyword;
                semantic = true;
            }
            Passage p = new Passage(c.getSourceType(), c.getSourceId(), c.getSourceTitle(), c.getText(), round(score));
            if (score > 0 && keep.test(p)) scored.add(p);
        }
        scored.sort(Comparator.comparingDouble(Passage::score).reversed());
        String method = semantic ? "hybrid: embeddings (" + space + ") 70% + keywords 30%" : "keyword overlap (no embeddings)";
        return new SearchResult(scored.subList(0, Math.min(k, scored.size())), method);
    }

    private List<float[]> embed(List<String> texts) {
        if (texts.isEmpty() || !embeddings.available()) return null;
        try {
            return embeddings.embed(texts).vectors();
        } catch (ServiceUnavailableException e) {
            log.warn("Indexing without embeddings: {}", e.getMessage());
            return null;
        }
    }

    private float[] embedQuery(String query) {
        List<float[]> v = embed(List.of(query.length() > 4000 ? query.substring(0, 4000) : query));
        return v == null ? null : v.getFirst();
    }

    /** Share of the query's distinct terms found in the passage. */
    private static double keywordScore(Set<String> queryTerms, String text) {
        if (queryTerms.isEmpty()) return 0;
        Set<String> textTerms = terms(text);
        long hits = queryTerms.stream().filter(textTerms::contains).count();
        return (double) hits / queryTerms.size();
    }

    static Set<String> terms(String text) {
        Set<String> out = new HashSet<>();
        var m = WORD.matcher(text.toLowerCase(Locale.ROOT));
        while (m.find()) {
            String w = m.group();
            if (w.length() > 2 && !STOP.contains(w)) out.add(w);
        }
        return out;
    }

    private static double dot(float[] a, float[] b) {
        if (a.length != b.length) return 0;
        double sum = 0;
        for (int i = 0; i < a.length; i++) sum += a[i] * b[i];
        return sum;
    }

    private static byte[] toBytes(float[] v) {
        ByteBuffer buf = ByteBuffer.allocate(v.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float f : v) buf.putFloat(f);
        return buf.array();
    }

    private static float[] fromBytes(byte[] bytes) {
        ByteBuffer buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        float[] v = new float[bytes.length / 4];
        for (int i = 0; i < v.length; i++) v[i] = buf.getFloat();
        return v;
    }

    private static double round(double score) {
        return Math.round(score * 1000) / 1000.0;
    }
}
