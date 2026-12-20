package dev.nischal.portfolio.project2.dao;

import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import dev.nischal.portfolio.common.llm.EmbeddingProperties;
import dev.nischal.portfolio.project2.config.RagProperties;
import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.repo.VerseEmbeddingRepository;
import lombok.extern.slf4j.Slf4j;
import org.bson.BinaryVector;
import org.bson.BsonBinary;
import org.bson.Document;
import org.bson.types.Binary;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

/**
 * Keeps vectors in their own collection, so the verse documents are never modified. One small document per chunk:
 * <pre>{ _id: "&lt;verseId&gt;#me0", h: &lt;64-bit fingerprint&gt;, v: BinData(int8 vector) }</pre>
 * Short field names and an int8 vector keep a chunk near 600 bytes, so about 110,000 chunks fit easily in the Atlas
 * free tier (which counts uncompressed data and indexes). The verse id is the part of {@code _id} before {@code #}.
 */
@Slf4j
@Repository
public class MongoVerseEmbeddingDao implements VerseEmbeddingRepository {

    static final String VECTOR = "v";
    static final String FINGERPRINT = "h";
    /** Measured on a local Atlas with 512 dimensions: about 560 bytes of document and 50 of _id index per chunk. */
    private static final long BYTES_PER_CHUNK_AT_512 = 620;
    private static final int READ_BATCH = 2_000;
    private static final List<String> SYSTEM_DATABASES = List.of("admin", "local", "config");

    private final MongoGateway mongo;
    private final String collection;
    private final int dimensions;

    public MongoVerseEmbeddingDao(MongoGateway mongo, RagProperties properties,
                                  EmbeddingProperties embedding) {
        this.mongo = mongo;
        this.collection = properties.collection();
        this.dimensions = embedding.dimensions();
    }

    @Override
    public Map<String, VerseEmbedding> findAll(boolean withVectors) {
        Map<String, VerseEmbedding> found = new HashMap<>();
        mongo.template().execute(collection, c -> {
            var query = c.find().batchSize(READ_BATCH);
            if (!withVectors) query = query.projection(Projections.include(FINGERPRINT));
            for (Document d : query) {
                String id = d.getString("_id");
                Number h = d.get(FINGERPRINT, Number.class);
                if (h == null) continue;   // not written by this version: embedded again, then deleted
                found.put(id, new VerseEmbedding(id, h.longValue(), withVectors ? toFloats(d.get(VECTOR)) : null));
            }
            return null;
        });
        return found;
    }

    @Override
    public void saveAll(List<VerseEmbedding> embeddings) {
        if (embeddings.isEmpty()) return;
        var writes = embeddings.stream()
                .map(e -> new ReplaceOneModel<>(Filters.eq("_id", e.chunkId()),
                        new Document("_id", e.chunkId()).append(FINGERPRINT, e.fingerprint())
                                .append(VECTOR, BinaryVector.int8Vector(Int8Vectors.quantize(e.vector()))),
                        new ReplaceOptions().upsert(true)))
                .toList();
        mongo.template().execute(collection, c -> c.bulkWrite(writes, new BulkWriteOptions().ordered(false)));
    }

    @Override
    public long deleteAllExcept(Collection<String> chunkIds) {
        return mongo.template().execute(collection, c -> c.deleteMany(Filters.nin("_id", chunkIds)).getDeletedCount());
    }

    /** Earlier versions stored float32 vectors with extra fields (4 times the size). They are derived data: drop them. */
    @Override
    public boolean dropOutdatedFormat() {
        if (!mongo.template().collectionExists(collection)) return false;
        boolean outdated = mongo.template().execute(collection,
                c -> c.find(Filters.or(Filters.exists("vector"), Filters.exists("space"))).limit(1).first() != null);
        if (outdated) mongo.template().dropCollection(collection);
        return outdated;
    }

    @Override
    public long bytesPerChunk() {
        return BYTES_PER_CHUNK_AT_512 - 512 + dimensions;
    }

    @Override
    public OptionalLong storageUsedBytes() {
        try {
            List<String> databases = new ArrayList<>();
            mongo.client().listDatabaseNames().forEach(databases::add);
            long used = 0;
            for (String name : databases) {
                if (SYSTEM_DATABASES.contains(name)) continue;
                Document stats = mongo.client().getDatabase(name).runCommand(new Document("dbStats", 1));
                used += stats.get("dataSize", Number.class).longValue() + stats.get("indexSize", Number.class).longValue();
            }
            return OptionalLong.of(used);
        } catch (RuntimeException e) {
            log.warn("Could not read the database size: {}", e.toString());
            return OptionalLong.empty();
        }
    }

    static float[] toFloats(Object stored) {
        BinaryVector vector = stored instanceof BinaryVector v ? v
                : stored instanceof Binary b ? new BsonBinary(b.getType(), b.getData()).asVector()
                : null;
        if (vector == null) {
            throw new IllegalStateException("Unexpected vector type: " + (stored == null ? "missing" : stored.getClass().getName()));
        }
        return switch (vector.getDataType()) {
            case INT8 -> Int8Vectors.toUnitFloats(vector.asInt8Vector().getData());
            case FLOAT32 -> vector.asFloat32Vector().getData();
            default -> throw new IllegalStateException("Unsupported vector type " + vector.getDataType());
        };
    }
}
