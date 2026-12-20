package dev.nischal.portfolio.project2.service.rag.impl;

import dev.nischal.portfolio.project2.service.rag.VectorIndex;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SelectingVectorIndexTest {

    private final VectorIndex atlas = mock(VectorIndex.class);
    private final InMemoryVectorIndex memory = new InMemoryVectorIndex();

    @Test
    void usesAtlasWhenTheDatabaseSupportsIt() {
        when(atlas.description()).thenReturn("Atlas Vector Search");
        SelectingVectorIndex index = new SelectingVectorIndex(atlas, memory, true);
        index.prepare();
        assertThat(index.holdsVectors()).isFalse();
        assertThat(index.description()).isEqualTo("Atlas Vector Search");
    }

    @Test
    void fallsBackToMemoryAndSaysWhy() {
        doThrow(new IllegalStateException("$listSearchIndexes is only allowed on Atlas")).when(atlas).prepare();
        SelectingVectorIndex index = new SelectingVectorIndex(atlas, memory, true);
        index.prepare();
        assertThat(index.holdsVectors()).isTrue();
        assertThat(index.description()).startsWith("In-memory exact search (Atlas Vector Search is not available");
    }

    @Test
    void memoryModeNeverTouchesAtlas() {
        SelectingVectorIndex index = new SelectingVectorIndex(atlas, memory, false);
        index.prepare();
        verify(atlas, never()).prepare();
        assertThat(index.description()).isEqualTo("In-memory exact search");
    }
}
