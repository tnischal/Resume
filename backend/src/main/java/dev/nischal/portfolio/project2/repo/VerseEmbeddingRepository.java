package dev.nischal.portfolio.project2.repo;

import dev.nischal.portfolio.project2.entity.VerseEmbedding;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

/** Stored vectors, so each chunk is embedded (and paid for) once rather than on every start. */
public interface VerseEmbeddingRepository {

    /**
     * Every stored chunk, by chunk id.
     *
     * @param withVectors false reads only ids and fingerprints, when the vectors are searched in the database
     */
    Map<String, VerseEmbedding> findAll(boolean withVectors);

    void saveAll(List<VerseEmbedding> embeddings);

    /** Removes stored chunks that no verse produces any more, including those of another model. Returns the count. */
    long deleteAllExcept(Collection<String> chunkIds);

    /** Drops the stored vectors if they were written in an older, larger format. Returns true when it did. */
    boolean dropOutdatedFormat();

    /** Bytes one stored chunk takes, data and index together, as the database counts them against a quota. */
    long bytesPerChunk();

    /** Data and index bytes the cluster uses now, as Atlas counts them for the free tier's limit; empty if unknown. */
    OptionalLong storageUsedBytes();
}
