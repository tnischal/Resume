package dev.nischal.portfolio.project2.service.rag.impl;

import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.service.rag.VectorIndex;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Exact nearest-neighbour search in memory. About 32,000 verses take some 65 MB and a few milliseconds per search, so
 * no vector database is needed at this size, and results are exact rather than approximate.
 */
@Component
public class InMemoryVectorIndex implements VectorIndex {

    private static final Comparator<Hit> BY_SCORE = Comparator.comparingDouble(Hit::score);

    private volatile List<VerseEmbedding> entries = List.of();

    @Override
    public void replaceAll(List<VerseEmbedding> embeddings) {
        entries = List.copyOf(embeddings);
    }

    @Override
    public List<Hit> search(float[] query, int k) {
        PriorityQueue<Hit> best = new PriorityQueue<>(BY_SCORE);   // worst of the best on top
        for (VerseEmbedding e : entries) {
            double score = dot(query, e.vector());
            if (best.size() < k) {
                best.add(new Hit(e.verseId(), score));
            } else if (score > best.element().score()) {
                best.remove();
                best.add(new Hit(e.verseId(), score));
            }
        }
        List<Hit> hits = new ArrayList<>(best);
        hits.sort(BY_SCORE.reversed());
        return hits;
    }

    @Override
    public int size() {
        return entries.size();
    }

    /** Vectors have unit length, so the dot product is the cosine similarity. */
    private static double dot(float[] a, float[] b) {
        float sum = 0;
        for (int i = 0; i < a.length; i++) sum += a[i] * b[i];
        return sum;
    }
}
