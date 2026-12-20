package dev.nischal.portfolio.project2.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.SearchIndexModel;
import com.mongodb.client.model.SearchIndexType;
import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.common.llm.EmbeddingClient;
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
import java.util.Objects;

import static dev.nischal.portfolio.project2.dao.MongoVerseEmbeddingDao.SPACE;
import static dev.nischal.portfolio.project2.dao.MongoVerseEmbeddingDao.VECTOR;
import static dev.nischal.portfolio.project2.dao.MongoVerseEmbeddingDao.VERSE_ID;

/**
 * Searches the stored chunks with Atlas Vector Search ({@code $vectorSearch}), an approximate (HNSW) nearest-neighbour
 * index kept by Atlas next to the collection. The app creates the index itself; see {@link #definition()}.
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
    private final EmbeddingClient embeddings;
    private final EmbeddingProperties embeddingSettings;
    private final String collection;
    private final String indexName;

    private volatile int verses;
    private volatile boolean queryable;

    public AtlasVectorIndex(MongoGateway mongo, EmbeddingClient embeddings, EmbeddingProperties embeddingSettings,
                            RagProperties settings) {
        this.mongo = mongo;
        this.embeddings = embeddings;
        this.embeddingSettings = embeddingSettings;
        this.collection = settings.collection();
        this.indexName = settings.atlasIndex();
    }

    /** The Atlas index: cosine similarity on the vector, and the embedding space as a pre-filter. */
    public Document definition() {
        return new Document("fields", List.of(
                new Document("type", "vector").append("path", VECTOR)
                        .append("numDimensions", embeddingSettings.dimensions()).append("similarity", "cosine"),
                new Document("type", "filter").append("path", SPACE)));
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
            } else if (!Objects.equals(dimensions(existing), embeddingSettings.dimensions())) {
                c.updateSearchIndex(indexName, definition());
                log.info("Updated the Atlas Vector Search index '{}' to {} dimensions", indexName, embeddingSettings.dimensions());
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
        List<Document> pipeline = List.of(
                new Document("$vectorSearch", new Document("index", indexName)
                        .append("path", VECTOR)
                        .append("queryVector", BinaryVector.floatVector(query))
                        .append("numCandidates", chunks * CANDIDATES_PER_RESULT)
                        .append("limit", chunks)
                        .append("filter", new Document(SPACE, embeddings.space()))),
                new Document("$project", new Document(VERSE_ID, 1).append("score", new Document("$meta", "vectorSearchScore"))),
                new Document("$sort", new Document("score", -1)),
                new Document("$group", new Document("_id", "$" + VERSE_ID)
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
        return "Atlas Vector Search";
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

    private static Integer dimensions(Document index) {
        Document definition = index.get("latestDefinition", Document.class);
        if (definition == null) return null;
        for (Document field : definition.getList("fields", Document.class)) {
            if ("vector".equals(field.getString("type"))) return field.getInteger("numDimensions");
        }
        return null;
    }
}
