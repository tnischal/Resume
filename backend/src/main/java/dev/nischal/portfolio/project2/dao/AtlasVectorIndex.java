package dev.nischal.portfolio.project2.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.SearchIndexModel;
import com.mongodb.client.model.SearchIndexType;
import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.common.llm.EmbeddingProperties;
import dev.nischal.portfolio.project2.config.RagProperties;
import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.service.rag.VectorIndex;
import lombok.extern.slf4j.Slf4j;
import org.bson.BinaryVector;
import org.bson.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static dev.nischal.portfolio.project2.dao.MongoVerseEmbeddingDao.VECTOR;

/**
 * Searches the stored chunks with Atlas Vector Search ({@code $vectorSearch}). By default it runs exact (ENN): it
 * compares the question with every chunk, which takes tens of milliseconds at this size and returns the true top 10.
 * With {@code RAG_ATLAS_EXACT=false} it uses the approximate HNSW index instead, which scales to millions of chunks. The app creates the index itself; see {@link #definition()}.
 * <p>
 * One query asks for the nearest {@code k * CHUNKS_PER_VERSE} chunks, then MongoDB groups them by verse, keeps each
 * verse's best chunk and returns the best {@code k} verses.
 */
@Slf4j
@Component
public class AtlasVectorIndex implements VectorIndex {

    /** Chunks fetched per wanted verse; a verse can match with several chunks (verse, meanings, explanation). */
    private static final int CHUNKS_PER_VERSE = 10;
    /** Candidates the HNSW search considers per chunk returned; more is more accurate and slower. */
    private static final int CANDIDATES_PER_RESULT = 10;

    private final MongoGateway mongo;
    private final EmbeddingProperties embeddingSettings;
    private final String collection;
    private final String indexName;
    private final boolean exact;

    private volatile int verses;
    private volatile boolean queryable;

    public AtlasVectorIndex(MongoGateway mongo, EmbeddingProperties embeddingSettings,
                            RagProperties settings) {
        this.mongo = mongo;
        this.embeddingSettings = embeddingSettings;
        this.collection = settings.collection();
        this.indexName = settings.atlasIndex();
        this.exact = settings.atlasExact();
    }

    /** The Atlas index: cosine similarity on the int8 vectors. */
    public Document definition() {
        return new Document("fields", List.of(
                new Document("type", "vector").append("path", VECTOR)
                        .append("numDimensions", embeddingSettings.dimensions()).append("similarity", "cosine")));
    }

    /**
     * Creates the vector index, or updates it when the vector size changed.
     *
     * @throws com.mongodb.MongoException when the database has no Atlas Search (a plain local MongoDB) or the user
     *                                    may not manage search indexes
     */
    @Override
    public void prepare() {
        if (!mongo.template().collectionExists(collection)) mongo.template().createCollection(collection);
        mongo.template().execute(collection, c -> {
            Document existing = findIndex(c);
            if (existing == null) {
                c.createSearchIndexes(List.of(new SearchIndexModel(indexName, definition(), SearchIndexType.vectorSearch())));
                log.info("Created the Atlas Vector Search index '{}' on {}", indexName, collection);
            } else if (!definition().get("fields").equals(fields(existing))) {
                c.updateSearchIndex(indexName, definition());
                log.info("Updated the Atlas Vector Search index '{}' to {}", indexName, definition().toJson());
            }
            return null;
        });
        queryable = false;
    }

    @Override
    public boolean holdsVectors() {
        return false;
    }

    /** The chunks already live in the collection; only the verse count is kept. */
    @Override
    public void replaceAll(List<VerseEmbedding> embeddings) {
        verses = (int) embeddings.stream().map(VerseEmbedding::verseId).distinct().count();
    }

    @Override
    public List<Hit> search(float[] query, int k) {
        requireQueryable();
        int chunks = k * CHUNKS_PER_VERSE;
        Document stage = new Document("index", indexName)
                .append("path", VECTOR)
                .append("queryVector", BinaryVector.int8Vector(Int8Vectors.quantize(query)))
                .append("limit", chunks);
        if (exact) stage.append("exact", true);
        else stage.append("numCandidates", chunks * CANDIDATES_PER_RESULT);
        List<Document> pipeline = List.of(
                new Document("$vectorSearch", stage),
                new Document("$project", new Document("score", new Document("$meta", "vectorSearchScore"))),
                new Document("$sort", new Document("score", -1)),
                // The verse id is the chunk id up to '#'.
                new Document("$group", new Document("_id", new Document("$arrayElemAt",
                                List.of(new Document("$split", List.of("$_id", "#")), 0)))
                        .append("chunkId", new Document("$first", "$_id"))
                        .append("score", new Document("$first", "$score"))),
                new Document("$sort", new Document("score", -1)),
                new Document("$limit", k));
        List<Hit> hits = new ArrayList<>(k);
        mongo.template().execute(collection, c -> {
            for (Document d : c.aggregate(pipeline)) {
                // For cosine, Atlas reports (1 + cosine) / 2; turn it back into the cosine the in-memory index reports.
                hits.add(new Hit(d.getString("_id"), d.getString("chunkId"), 2 * d.getDouble("score") - 1));
            }
            return null;
        });
        return hits;
    }

    @Override
    public int size() {
        return verses;
    }

    @Override
    public String description() {
        return exact ? "Atlas Vector Search (exact)" : "Atlas Vector Search (approximate)";
    }

    /** Atlas builds the index in the background; until it is queryable, $vectorSearch would silently find nothing. */
    private void requireQueryable() {
        if (queryable) return;
        Document index = mongo.template().execute(collection, AtlasVectorIndex.this::findIndex);
        queryable = index != null && Boolean.TRUE.equals(index.getBoolean("queryable"));
        if (!queryable) {
            throw new ServiceUnavailableException("The Atlas search index is still being built ("
                    + (index == null ? "missing" : index.getString("status")) + "). Please try again in a minute.");
        }
    }

    private Document findIndex(MongoCollection<Document> c) {
        for (Document index : c.listSearchIndexes().name(indexName)) return index;
        return null;
    }

    private static Object fields(Document index) {
        Document definition = index.get("latestDefinition", Document.class);
        return definition == null ? null : definition.get("fields");
    }
}
