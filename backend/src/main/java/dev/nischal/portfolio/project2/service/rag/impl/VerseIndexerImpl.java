package dev.nischal.portfolio.project2.service.rag.impl;

import dev.nischal.portfolio.common.llm.EmbeddingClient;
import dev.nischal.portfolio.common.llm.EmbeddingResult;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.project2.config.MongoSettings;
import dev.nischal.portfolio.project2.config.RagProperties;
import dev.nischal.portfolio.project2.dto.rag.IndexStatus;
import dev.nischal.portfolio.project2.dto.rag.IndexStatus.State;
import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.repo.VerseCorpusRepository;
import dev.nischal.portfolio.project2.repo.VerseEmbeddingRepository;
import dev.nischal.portfolio.project2.service.rag.VectorIndex;
import dev.nischal.portfolio.project2.service.rag.VerseChunker;
import dev.nischal.portfolio.project2.service.rag.VerseChunker.Chunk;
import dev.nischal.portfolio.project2.service.rag.VerseIndexer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads every verse, reuses the stored vector when its text is unchanged, and embeds only the rest. The first run
 * embeds everything; later starts just load the vectors. A failed run keeps what it saved and continues from there.
 */
@Slf4j
@Service
public class VerseIndexerImpl implements VerseIndexer {

    /** Make freshly embedded verses searchable every so many batches, so a first run is usable early. */
    private static final int PUBLISH_EVERY_BATCHES = 10;
    /** Keeps a batch of long Devanagari texts below the API's 300,000 tokens per request. */
    private static final int MAX_BATCH_CHARS = 200_000;
    private static final long RETRY_AFTER_MS = 60_000;

    private final VerseCorpusRepository corpus;
    private final VerseEmbeddingRepository store;
    private final EmbeddingClient embeddings;
    private final LlmClient llm;
    private final VerseChunker chunker;
    private final VectorIndex index;
    private final RagProperties settings;
    private final boolean databaseConfigured;

    private volatile State state = State.OFFLINE;
    private volatile String message;
    private volatile int processed;
    private volatile long failedAt;

    public VerseIndexerImpl(VerseCorpusRepository corpus, VerseEmbeddingRepository store, EmbeddingClient embeddings,
                            LlmClient llm, VerseChunker chunker, VectorIndex index, RagProperties settings,
                            MongoSettings mongo) {
        this.corpus = corpus;
        this.store = store;
        this.embeddings = embeddings;
        this.llm = llm;
        this.chunker = chunker;
        this.index = index;
        this.settings = settings;
        this.databaseConfigured = mongo.configured();
        this.message = offlineReason();
    }

    @Override
    public IndexStatus status() {
        return new IndexStatus(state, index.size(), processed, embeddings.space(), llm.model(), index.description(), message);
    }

    @EventListener(ApplicationReadyEvent.class)
    void onStart() {
        ensureStarted();
    }

    @Override
    public synchronized void ensureStarted() {
        boolean retryDue = state == State.FAILED && System.currentTimeMillis() - failedAt > RETRY_AFTER_MS;
        if (offlineReason() != null || !(state == State.OFFLINE || retryDue)) return;
        state = State.INDEXING;
        message = null;
        Thread.ofVirtual().name("verse-indexer").start(this::run);
    }

    private String offlineReason() {
        if (!databaseConfigured) return "The scripture database is not connected: set MONGODB_URI on the server.";
        if (!embeddings.available()) return "AI search is off: set OPENAI_API_KEY on the server.";
        if (!settings.autoIndex()) return "Verse indexing is switched off: set RAG_AUTO_INDEX=true on the server.";
        return null;
    }

    private void run() {
        try {
            index.prepare();
            Run run = new Run(store.findAll(embeddings.space(), index.holdsVectors()));
            corpus.forEachVerse(run::accept);
            run.finish();
            state = State.READY;
            log.info("Verse index ready ({}): {} verses, {} chunks, {} newly embedded, {} tokens, ${}", index.description(),
                    index.size(), run.ready.size(), run.embedded, run.tokens, String.format("%.4f", run.costUsd));
        } catch (RuntimeException e) {
            log.warn("Verse indexing stopped", e);
            failedAt = System.currentTimeMillis();
            message = "Preparing the verses was interrupted. It continues automatically on the next question.";
            state = State.FAILED;
        }
    }

    /** The working state of one pass over the corpus. */
    private final class Run {
        private final Map<String, VerseEmbedding> stored;
        private final List<VerseEmbedding> ready = new ArrayList<>();
        private final List<Chunk> pending = new ArrayList<>();
        private int pendingChars;
        private int batches;
        private int seen;
        private int embedded;
        private long tokens;
        private double costUsd;

        Run(Map<String, VerseEmbedding> stored) {
            this.stored = stored;
            processed = 0;
        }

        void accept(Chaupai verse) {
            chunker.toChunks(verse).forEach(this::accept);
            processed = ++seen;
        }

        private void accept(Chunk chunk) {
            VerseEmbedding known = stored.get(chunk.id());
            if (known != null && known.textHash().equals(chunk.hash())) {
                ready.add(known);
            } else {
                pending.add(chunk);
                pendingChars += chunk.text().length();
                if (pending.size() >= settings.batchSize() || pendingChars >= MAX_BATCH_CHARS) embedPending();
            }
        }

        void finish() {
            embedPending();
            index.replaceAll(ready);
            removeStale();
        }

        /** Chunks no verse produces any more (an edited explanation, an older chunking, another model) leave the index. */
        private void removeStale() {
            if (ready.isEmpty()) return;   // nothing read (a wrong database name?): keep what is stored
            try {
                long removed = store.deleteAllExcept(ready.stream().map(VerseEmbedding::chunkId).toList());
                if (removed > 0) log.info("Removed {} stale chunks from the vector collection", removed);
            } catch (DataAccessException e) {
                log.warn("Stale chunks could not be removed: {}", e.toString());
            }
        }

        private void embedPending() {
            if (pending.isEmpty()) return;
            EmbeddingResult result = embeddings.embed(pending.stream().map(Chunk::text).toList());
            List<VerseEmbedding> fresh = new ArrayList<>(pending.size());
            for (int i = 0; i < pending.size(); i++) {
                fresh.add(new VerseEmbedding(pending.get(i).id(), pending.get(i).hash(), result.vectors().get(i)));
            }
            pending.clear();
            pendingChars = 0;
            save(fresh);
            // In the database index the vectors are only needed there; keeping them here too would double the memory.
            ready.addAll(index.holdsVectors() ? fresh : fresh.stream().map(VerseEmbedding::withoutVector).toList());
            embedded += fresh.size();
            tokens += result.tokens();
            costUsd += result.costUsd();
            if (++batches % PUBLISH_EVERY_BATCHES == 0) index.replaceAll(ready);
        }

        /** A read-only database user still gets a working search; the vectors just aren't kept for the next start. */
        private void save(List<VerseEmbedding> fresh) {
            try {
                store.saveAll(embeddings.space(), fresh);
            } catch (DataAccessException e) {
                if (!index.holdsVectors()) throw e;   // the database index has nothing to search without them
                if (message == null) log.warn("Vectors can't be saved, so they will be embedded again next start: {}", e.toString());
                message = "The vectors can't be saved to the database, so they are prepared again after every restart.";
            }
        }
    }
}
