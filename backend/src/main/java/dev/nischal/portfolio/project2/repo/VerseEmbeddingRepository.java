package dev.nischal.portfolio.project2.repo;

import dev.nischal.portfolio.project2.entity.VerseEmbedding;

import java.util.List;
import java.util.Map;

/** Stored vectors, so each chunk is embedded (and paid for) once rather than on every start. */
public interface VerseEmbeddingRepository {

    /** All vectors of one embedding space, by chunk id. */
    Map<String, VerseEmbedding> findAll(String space);

    void saveAll(String space, List<VerseEmbedding> embeddings);
}
