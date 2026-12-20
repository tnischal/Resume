package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.entity.VerseEmbedding;

import java.util.List;

/**
 * Finds the verses closest in meaning to a question. Implementations: Atlas Vector Search in the database, and an exact
 * search in memory for databases without it.
 */
public interface VectorIndex {

    /** @param chunkId the part of the verse (verse, a meaning, or a passage of its explanation) that matched best */
    record Hit(String verseId, String chunkId, double score) {
    }

    /** Readies the index before chunks are written, for example by creating the Atlas search index. */
    default void prepare() {
    }

    /** True when the index searches vectors held in memory, so {@link #replaceAll} must be given the vectors. */
    boolean holdsVectors();

    /** Publishes the current chunks at once; searches running meanwhile keep using the old ones. */
    void replaceAll(List<VerseEmbedding> embeddings);

    /** The {@code k} nearest verses by cosine similarity, best first. A verse counts once, by its best chunk. */
    List<Hit> search(float[] query, int k);

    /** Verses in the index, however many chunks each has. */
    int size();

    /** How the search runs, for the status line and the trace. */
    String description();
}
