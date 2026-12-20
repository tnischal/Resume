package dev.nischal.portfolio.project2.service.rag.impl;

import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.service.rag.VectorIndex.Hit;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryVectorIndexTest {

    private final InMemoryVectorIndex index = new InMemoryVectorIndex();

    @Test
    void returnsTheNearestVersesBestFirst() {
        index.replaceAll(List.of(
                new VerseEmbedding("far", 0L, new float[]{0, 1}),
                new VerseEmbedding("best", 0L, new float[]{1, 0}),
                new VerseEmbedding("opposite", 0L, new float[]{-1, 0}),
                new VerseEmbedding("near", 0L, new float[]{0.8f, 0.6f})));

        assertThat(index.search(new float[]{1, 0}, 2)).extracting(Hit::verseId).containsExactly("best", "near");
    }

    @Test
    void countsAVerseOnceByItsBestChunk() {
        index.replaceAll(List.of(
                new VerseEmbedding("a", 0L, new float[]{0, 1}),
                new VerseEmbedding("a#ee0", 0L, new float[]{1, 0}),
                new VerseEmbedding("a#me0", 0L, new float[]{0.9f, 0.436f}),
                new VerseEmbedding("b", 0L, new float[]{0.8f, 0.6f})));

        assertThat(index.size()).isEqualTo(2);
        assertThat(index.search(new float[]{1, 0}, 2)).extracting(Hit::chunkId).containsExactly("a#ee0", "b");
    }

    @Test
    void asksForMoreThanThereIs() {
        index.replaceAll(List.of(new VerseEmbedding("only", 0L, new float[]{1, 0})));
        assertThat(index.search(new float[]{1, 0}, 10)).hasSize(1);
    }
}
