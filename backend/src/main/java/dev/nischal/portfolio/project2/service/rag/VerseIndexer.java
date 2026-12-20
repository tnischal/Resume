package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.dto.rag.IndexStatus;

/** Keeps the vector index in step with the verses in the database. */
public interface VerseIndexer {

    IndexStatus status();

    /** Starts indexing in the background unless it is already running, finished, or switched off. */
    void ensureStarted();
}
