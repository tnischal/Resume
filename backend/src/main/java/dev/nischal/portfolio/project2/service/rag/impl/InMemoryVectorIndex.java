package dev.nischal.portfolio.project2.service.rag.impl;

import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.service.rag.VectorIndex;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Exact nearest-neighbour search in memory, used when the database has no Atlas Vector Search (a local MongoDB, for
 * example). About 110,000 chunks of 512 numbers take some 230 MB and a few tens of milliseconds per search.
 */
@Component
public class InMemoryVectorIndex implements VectorIndex {

    private static final Comparator<Hit> BY_SCORE = Comparator.comparingDouble(Hit::score);

    /** A verse with all its chunks, so it can appear only once in the results. */
    private record Verse(String id, List<VerseEmbedding> chunks) {
    }

    private volatile List<Verse> verses = List.of();

    @Override
    public boolean holdsVectors() {
        return true;
    }

    @Override
    public void replaceAll(List<VerseEmbedding> embeddings) {
        Map<String, List<VerseEmbedding>> byVerse = new LinkedHashMap<>();
        for (VerseEmbedding e : embeddings) byVerse.computeIfAbsent(e.verseId(), id -> new ArrayList<>(4)).add(e);
        verses = byVerse.entrySet().stream().map(v -> new Verse(v.getKey(), v.getValue())).toList();
    }

    @Override
    public List<Hit> search(float[] query, int k) {
        PriorityQueue<Hit> best = new PriorityQueue<>(BY_SCORE);   // worst of the best on top
        for (Verse verse : verses) {
            VerseEmbedding closest = null;
            double score = Double.NEGATIVE_INFINITY;
            for (VerseEmbedding chunk : verse.chunks()) {
                double s = dot(query, chunk.vector());
                if (s > score) {
                    score = s;
                    closest = chunk;
                }
            }
            if (closest == null || (best.size() == k && score <= best.element().score())) continue;
            if (best.size() == k) best.remove();
            best.add(new Hit(verse.id(), closest.chunkId(), score));
        }
        List<Hit> hits = new ArrayList<>(best);
        hits.sort(BY_SCORE.reversed());
        return hits;
    }

    @Override
    public int size() {
        return verses.size();
    }

    @Override
    public String description() {
        return "In-memory exact search";
    }

    /** Vectors have unit length, so the dot product is the cosine similarity. */
    private static double dot(float[] a, float[] b) {
        float sum = 0;
        for (int i = 0; i < a.length; i++) sum += a[i] * b[i];
        return sum;
    }
}
