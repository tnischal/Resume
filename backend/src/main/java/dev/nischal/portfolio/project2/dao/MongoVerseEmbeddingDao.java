package dev.nischal.portfolio.project2.dao;

import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import dev.nischal.portfolio.project2.config.RagProperties;
import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.repo.VerseEmbeddingRepository;
import org.bson.BinaryVector;
import org.bson.Document;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps vectors in their own collection, so the verse documents are never modified. One document per chunk:
 * <pre>{ _id: "&lt;verseId&gt;#me0", verseId, part, space, textHash, vector: BinData(float32 vector) }</pre>
 * The vector uses BSON's float32 vector type, which Atlas Vector Search indexes directly and which takes a third of
 * the space of an array of numbers.
 */
@Repository
public class MongoVerseEmbeddingDao implements VerseEmbeddingRepository {

    static final String VERSE_ID = "verseId";
    static final String SPACE = "space";
    static final String VECTOR = "vector";
    private static final int READ_BATCH = 2_000;

    private final MongoGateway mongo;
    private final String collection;

    public MongoVerseEmbeddingDao(MongoGateway mongo, RagProperties properties) {
        this.mongo = mongo;
        this.collection = properties.collection();
    }

    @Override
    public Map<String, VerseEmbedding> findAll(String space, boolean withVectors) {
        Map<String, VerseEmbedding> found = new HashMap<>();
        mongo.template().execute(collection, c -> {
            // Documents written before chunks had a verseId field are ignored, embedded again, then deleted.
            var query = c.find(Filters.and(Filters.eq(SPACE, space), Filters.exists(VERSE_ID))).batchSize(READ_BATCH);
            if (!withVectors) query = query.projection(Projections.include("textHash"));
            for (Document d : query) {
                String id = d.getString("_id");
                found.put(id, new VerseEmbedding(id, d.getString("textHash"), withVectors ? toFloats(d.get(VECTOR)) : null));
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
                        new Document("_id", e.chunkId()).append(VERSE_ID, e.verseId())
                                .append("part", e.chunkId().substring(e.verseId().length() + 1))
                                .append(SPACE, space).append("textHash", e.textHash())
                                .append(VECTOR, BinaryVector.floatVector(e.vector())),
                        new ReplaceOptions().upsert(true)))
                .toList();
        mongo.template().execute(collection, c -> c.bulkWrite(writes, new BulkWriteOptions().ordered(false)));
    }

    @Override
    public long deleteAllExcept(Collection<String> chunkIds) {
        return mongo.template().execute(collection, c -> c.deleteMany(Filters.nin("_id", chunkIds)).getDeletedCount());
    }

    static float[] toFloats(Object stored) {
        if (stored instanceof BinaryVector vector) return vector.asFloat32Vector().getData();
        if (stored instanceof org.bson.types.Binary binary) {
            return new org.bson.BsonBinary(binary.getType(), binary.getData()).asVector().asFloat32Vector().getData();
        }
        throw new IllegalStateException("Unexpected vector type: " + (stored == null ? "missing" : stored.getClass().getName()));
    }
}
