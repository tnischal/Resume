package dev.nischal.portfolio.project2.dao;

import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import dev.nischal.portfolio.project2.config.RagProperties;
import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.repo.VerseEmbeddingRepository;
import org.bson.Document;
import org.bson.types.Binary;
import org.springframework.stereotype.Repository;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps vectors in their own collection, so the verse documents are never modified.
 * A vector is stored as packed 32-bit floats (2 KB for 512 numbers, a fifth of a BSON array).
 */
@Repository
public class MongoVerseEmbeddingDao implements VerseEmbeddingRepository {

    private static final int READ_BATCH = 2_000;

    private final MongoGateway mongo;
    private final String collection;

    public MongoVerseEmbeddingDao(MongoGateway mongo, RagProperties properties) {
        this.mongo = mongo;
        this.collection = properties.collection();
    }

    @Override
    public Map<String, VerseEmbedding> findAll(String space) {
        Map<String, VerseEmbedding> found = new HashMap<>();
        mongo.template().execute(collection, c -> {
            for (Document d : c.find(Filters.eq("space", space)).batchSize(READ_BATCH)) {
                String id = d.getString("_id");
                found.put(id, new VerseEmbedding(id, d.getString("textHash"), unpack(d.get("vector", Binary.class).getData())));
            }
            return null;
        });
        return found;
    }

    @Override
    public void saveAll(String space, List<VerseEmbedding> embeddings) {
        if (embeddings.isEmpty()) return;
        var writes = embeddings.stream()
                .map(e -> new ReplaceOneModel<>(Filters.eq("_id", e.chunkId()),
                        new Document("_id", e.chunkId()).append("space", space).append("textHash", e.textHash())
                                .append("vector", new Binary(pack(e.vector()))),
                        new ReplaceOptions().upsert(true)))
                .toList();
        mongo.template().execute(collection, c -> c.bulkWrite(writes, new BulkWriteOptions().ordered(false)));
    }

    static byte[] pack(float[] vector) {
        ByteBuffer buffer = ByteBuffer.allocate(vector.length * Float.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        buffer.asFloatBuffer().put(vector);
        return buffer.array();
    }

    static float[] unpack(byte[] bytes) {
        float[] vector = new float[bytes.length / Float.BYTES];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(vector);
        return vector;
    }
}
