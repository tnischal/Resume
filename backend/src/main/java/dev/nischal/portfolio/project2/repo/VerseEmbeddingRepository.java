package dev.nischal.portfolio.project2.repo;

import dev.nischal.portfolio.project2.entity.VerseEmbedding;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Stored vectors, so each chunk is embedded (and paid for) once rather than on every start. */
public interface VerseEmbeddingRepository {

    /**
     * All chunks of one embedding space, by chunk id.
     *
     * @param withVectors false reads only ids and hashes, when the vectors are searched in the database
     */
    Map<String, VerseEmbedding> findAll(String space, boolean withVectors);

    void saveAll(String space, List<VerseEmbedding> embeddings);

    /** Removes stored chunks that no verse produces any more, including those of another model. Returns the count. */
    long deleteAllExcept(Collection<String> chunkIds);
}
