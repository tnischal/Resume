package dev.nischal.portfolio.project2.service.rag.impl;

import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.common.llm.EmbeddingClient;
import dev.nischal.portfolio.common.llm.EmbeddingResult;
import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.project2.config.RagProperties;
import dev.nischal.portfolio.project2.dto.rag.AskAnswer;
import dev.nischal.portfolio.project2.dto.rag.IndexStatus;
import dev.nischal.portfolio.project2.dto.rag.RagStep;
import dev.nischal.portfolio.project2.dto.rag.SourceVerse;
import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.entity.VerseEmbedding;
import dev.nischal.portfolio.project2.repo.VerseCorpusRepository;
import dev.nischal.portfolio.project2.service.rag.VerseChunker;
import dev.nischal.portfolio.project2.service.rag.VerseIndexer;
import dev.nischal.portfolio.project2.service.reader.ChaupaiMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AskServiceImplTest {

    private final EmbeddingClient embeddings = mock(EmbeddingClient.class);
    private final LlmClient llm = mock(LlmClient.class);
    private final VerseCorpusRepository corpus = mock(VerseCorpusRepository.class);
    private final VerseIndexer indexer = mock(VerseIndexer.class);
    private final InMemoryVectorIndex index = new InMemoryVectorIndex();
    private final AskServiceImpl service = new AskServiceImpl(embeddings, index, indexer, corpus, new ChaupaiMapper(),
            new VerseChunker(), llm, new RagProperties(10, true, "c", "memory", "i", true, 0, 200, 50, 500));

    @BeforeEach
    void twelveVersesWhereLowerNumbersMatchBetter() {
        index.replaceAll(IntStream.rangeClosed(1, 12).mapToObj(i -> new VerseEmbedding("v" + i, 0L, unit(i))).toList());
        when(embeddings.space()).thenReturn("test/2");
        when(embeddings.embed(any())).thenReturn(new EmbeddingResult(List.of(unit(0)), 5, 0.1));
        when(llm.model()).thenReturn("test-model");
        // The database answers in its own order.
        when(corpus.findByIds(any())).thenAnswer(call -> {
            List<String> ids = new ArrayList<>(call.<List<String>>getArgument(0));
            return ids.reversed().stream().map(AskServiceImplTest::verse).toList();
        });
    }

    @Test
    void answersFromTheTenBestVersesInOrderOfRelevance() {
        when(llm.complete(any(), contains("[10] "), anyInt())).thenReturn(Optional.of(
                new LlmCall("test-model", "", "", "Love is the path [2][1], not [11].", 100, 20, 1, 0.2)));
        List<RagStep> steps = new ArrayList<>();

        AskAnswer answer = service.ask("  What is   love? ", steps::add);

        assertThat(answer.sources()).hasSize(10).extracting(SourceVerse::verse).startsWith("v1", "v2", "v3").doesNotContain("v11");
        assertThat(answer.cited()).containsExactly(1, 2);   // [11] was never given to the model
        assertThat(answer.tokens()).isEqualTo(125);
        assertThat(steps).extracting(RagStep::id).containsExactly("embed", "search", "load", "answer");
    }

    @Test
    void givesTheModelTheExplanationThatMatched() {
        index.replaceAll(List.of(new VerseEmbedding("v1", 0L, unit(9)), new VerseEmbedding("v1#ee0", 0L, unit(1))));
        when(corpus.findByIds(List.of("v1"))).thenAnswer(call -> {
            Chaupai c = verse("v1");
            c.setEnglishExplanation("Love alone reaches Paramdham.");
            return List.of(c);
        });
        when(llm.complete(any(), contains("Explanation: Love alone reaches Paramdham."), anyInt())).thenReturn(Optional.of(
                new LlmCall("test-model", "", "", "Through love [1].", 100, 20, 1, 0.2)));

        AskAnswer answer = service.ask("How is it reached?", step -> { });

        assertThat(answer.answer()).isEqualTo("Through love [1].");
        assertThat(answer.sources()).singleElement().extracting(SourceVerse::explanation).isEqualTo("Love alone reaches Paramdham.");
    }

    @Test
    void stillReturnsTheVersesWhenTheModelFails() {
        when(llm.complete(any(), any(), anyInt())).thenReturn(Optional.empty());
        AskAnswer answer = service.ask("What is love?", step -> { });
        assertThat(answer.answer()).isNull();
        assertThat(answer.sources()).hasSize(10);
    }

    @Test
    void saysWhyWhenNothingIsIndexed() {
        index.replaceAll(List.of());
        when(indexer.status()).thenReturn(new IndexStatus(IndexStatus.State.OFFLINE, 0, 0, "", "", "", "Not connected"));
        assertThatThrownBy(() -> service.ask("What is love?", step -> { }))
                .isInstanceOf(ServiceUnavailableException.class).hasMessage("Not connected");
    }

    @Test
    void rejectsEmptyAndVeryLongQuestions() {
        assertThatThrownBy(() -> service.ask(" ", step -> { })).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.ask("x".repeat(51), step -> { })).isInstanceOf(IllegalArgumentException.class);
    }

    private static float[] unit(int step) {
        double angle = step * 0.1;
        return new float[]{(float) Math.cos(angle), (float) Math.sin(angle)};
    }

    private static Chaupai verse(String id) {
        Chaupai c = new Chaupai();
        c.setId(id);
        c.setChaupai(id);
        return c;
    }
}
