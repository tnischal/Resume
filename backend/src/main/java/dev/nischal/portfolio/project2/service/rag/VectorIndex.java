package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.entity.VerseEmbedding;

import java.util.List;

/** Finds the verses closest in meaning to a question. Swap in Atlas Vector Search or pgvector without touching callers. */
public interface VectorIndex {

    /** @param chunkId the part of the verse (verse and meaning, or a passage of its explanation) that matched best */
    record Hit(String verseId, String chunkId, double score) {
    }

    /** Replaces the whole index at once; searches running meanwhile keep using the old one. */
    void replaceAll(List<VerseEmbedding> embeddings);

    /** The {@code k} nearest verses by cosine similarity, best first. A verse counts once, by its best chunk. */
    List<Hit> search(float[] query, int k);

    /** Verses in the index, however many chunks each has. */
    int size();
}
