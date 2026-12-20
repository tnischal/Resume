package dev.nischal.portfolio.project2.service.rag.impl;

import dev.nischal.portfolio.project2.config.RagProperties;
import dev.nischal.portfolio.project2.dao.AtlasVectorIndex;
import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.service.rag.VectorIndex;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The index the rest of the app uses. With {@code RAG_VECTOR_SEARCH=atlas} it uses Atlas Vector Search, and falls back
 * to the in-memory search when the database can't run it (a plain local MongoDB, or a user who may not create search
 * indexes). The choice is made once per indexing run, in {@link #prepare()}.
 */
@Slf4j
@Primary
@Component
public class SelectingVectorIndex implements VectorIndex {

    private final VectorIndex atlas;
    private final VectorIndex memory;
    private final boolean atlasWanted;

    private volatile VectorIndex active;
    private volatile String fallbackReason;

    @Autowired
    public SelectingVectorIndex(AtlasVectorIndex atlas, InMemoryVectorIndex memory, RagProperties settings) {
        this(atlas, memory, "atlas".equalsIgnoreCase(settings.vectorSearch()));
    }

    SelectingVectorIndex(VectorIndex atlas, VectorIndex memory, boolean atlasWanted) {
        this.atlas = atlas;
        this.memory = memory;
        this.atlasWanted = atlasWanted;
        this.active = memory;
    }

    @Override
    public void prepare() {
        if (!atlasWanted) {
            active = memory;
            return;
        }
        try {
            atlas.prepare();
            active = atlas;
            fallbackReason = null;
        } catch (RuntimeException e) {
            fallbackReason = "Atlas Vector Search is not available on this database";
            log.warn("{}, so the search runs in memory: {}", fallbackReason, e.toString());
            active = memory;
        }
    }

    @Override
    public boolean holdsVectors() {
        return active.holdsVectors();
    }

    @Override
    public void replaceAll(List<VerseEmbedding> embeddings) {
        active.replaceAll(embeddings);
    }

    @Override
    public List<Hit> search(float[] query, int k) {
        return active.search(query, k);
    }

    @Override
    public int size() {
        return active.size();
    }

    @Override
    public String description() {
        return fallbackReason == null ? active.description() : active.description() + " (" + fallbackReason + ")";
    }
}
