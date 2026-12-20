package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.service.rag.VerseChunker.Chunk;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class VerseChunkerTest {

    private final VerseChunker chunker = new VerseChunker();

    private static Chaupai verse(String meaning) {
        Chaupai c = new Chaupai();
        c.setId("v1");
        c.setBookName("रास");
        c.setChaupai("सुणजो साथ");
        c.setEnglishMeaning(meaning);
        c.setHindiMeaning("None");
        return c;
    }

    @Test
    void chunkHoldsVerseAndMeaningButNotEmptyFields() {
        assertThat(chunker.toChunks(verse("Listen, friends")).getFirst().text())
                .contains("Book: रास", "Verse: सुणजो साथ", "Meaning: Listen, friends")
                .doesNotContain("None", "Transliteration");
    }

    @Test
    void hashChangesOnlyWhenTheTextChanges() {
        assertThat(chunker.toChunks(verse("a")).getFirst().hash()).isEqualTo(chunker.toChunks(verse("a")).getFirst().hash())
                .isNotEqualTo(chunker.toChunks(verse("b")).getFirst().hash());
    }

    @Test
    void longExplanationGetsItsOwnChunksAndLosesNoText() {
        Chaupai c = verse("Listen");
        String explanation = IntStream.range(0, 400).mapToObj(i -> "Sentence " + i + ".").collect(Collectors.joining(" "));
        c.setEnglishExplanation(explanation);

        List<Chunk> chunks = chunker.toChunks(c);

        assertThat(chunks.getFirst().id()).isEqualTo("v1");
        assertThat(chunks.getFirst().text()).doesNotContain("Sentence");
        List<String> passages = chunks.stream().skip(1)
                .map(x -> x.text().substring(x.text().indexOf("Explanation: ") + 13).strip()).toList();
        assertThat(passages).hasSizeGreaterThan(3).allMatch(x -> x.length() <= VerseChunker.MAX_PART && x.endsWith("."));
        assertThat(String.join(" ", passages)).isEqualTo(explanation);

        // The LLM gets the passage that matched with its neighbours, not the whole commentary.
        assertThat(chunker.explanationExcerpt(c, "v1#en2")).contains(passages.get(1), passages.get(2), passages.get(3))
                .startsWith("… ").doesNotContain("Sentence 0.");
        assertThat(chunker.explanationExcerpt(c, "v1")).startsWith("Sentence 0.").endsWith(" …");
    }

    @Test
    void meaningTooLongForTheMainChunkIsStillFullySearchable() {
        assertThat(chunker.toChunks(verse("word ".repeat(400) + "ending"))).extracting(Chunk::text)
                .anyMatch(text -> text.contains("ending"));
    }

    @Test
    void fallsBackToTheHindiExplanation() {
        Chaupai c = verse("Listen");
        assertThat(chunker.explanationExcerpt(c, "v1")).isNull();
        c.setHindiExplanation("प्रेम ही मार्ग है।");
        assertThat(chunker.explanationExcerpt(c, "v1")).isEqualTo("प्रेम ही मार्ग है।");
        assertThat(chunker.explanationExcerpt(c, "v1#hi0")).isEqualTo("प्रेम ही मार्ग है।");
    }
}
