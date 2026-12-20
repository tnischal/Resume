package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.service.rag.VerseChunker.Chunk;
import dev.nischal.portfolio.project2.service.rag.VerseChunker.Part;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class VerseChunkerTest {

    private final VerseChunker chunker = new VerseChunker();

    private static Chaupai verse(String meaning) {
        Chaupai c = new Chaupai();
        c.setId("v1");
        c.setBookName("रास");
        c.setChaupai("सुणजो साथ\\nवचन");   // line breaks are stored as a literal \n
        c.setChaupaiInEnglish("Sunajo saath");
        c.setEnglishMeaning(meaning);
        c.setHindiMeaning("None");
        return c;
    }

    @Test
    void verseAndEachMeaningAreSeparateChunks() {
        Chaupai c = verse("Listen, friends");
        c.setHindiMeaning("सुनो, साथियो");

        assertThat(chunker.toChunks(c)).extracting(Chunk::id, Chunk::part, Chunk::text).containsExactly(
                tuple("v1#v", Part.VERSE, "सुणजो साथ\nवचन\nSunajo saath"),
                tuple("v1#me0", Part.ENGLISH_MEANING, "Listen, friends"),
                tuple("v1#mh0", Part.HINDI_MEANING, "सुनो, साथियो"));
    }

    @Test
    void emptyFieldsMakeNoChunk() {
        assertThat(chunker.toChunks(verse("None"))).extracting(Chunk::id).containsExactly("v1#v");
    }

    @Test
    void hashChangesOnlyWhenTheTextChanges() {
        assertThat(chunker.toChunks(verse("a")).get(1).hash()).isEqualTo(chunker.toChunks(verse("a")).get(1).hash())
                .isNotEqualTo(chunker.toChunks(verse("b")).get(1).hash());
    }

    @Test
    void longExplanationIsCutIntoPassagesAndLosesNoText() {
        Chaupai c = verse("Listen");
        String explanation = IntStream.range(0, 400).mapToObj(i -> "Sentence " + i + ".").collect(Collectors.joining(" "));
        c.setEnglishExplanation(explanation);

        List<Chunk> passages = chunker.toChunks(c).stream().filter(x -> x.part() == Part.ENGLISH_EXPLANATION).toList();

        assertThat(passages.getFirst().id()).isEqualTo("v1#ee0");
        assertThat(passages).hasSizeGreaterThan(3)
                .allMatch(x -> x.text().length() <= VerseChunker.MAX_PART && x.text().endsWith("."));
        assertThat(passages.stream().map(Chunk::text).collect(Collectors.joining(" "))).isEqualTo(explanation);

        // The LLM gets the passage that matched with its neighbours, not the whole commentary.
        assertThat(chunker.explanationExcerpt(c, "v1#ee2"))
                .contains(passages.get(1).text(), passages.get(2).text(), passages.get(3).text())
                .startsWith("… ").doesNotContain("Sentence 0.");
        assertThat(chunker.explanationExcerpt(c, "v1#me0")).startsWith("Sentence 0.").endsWith(" …");
    }

    @Test
    void longMeaningIsSplitToo() {
        assertThat(chunker.toChunks(verse("word ".repeat(400) + "ending"))).extracting(Chunk::id)
                .contains("v1#me0", "v1#me1");
    }

    @Test
    void knowsWhichPartAChunkIs() {
        assertThat(VerseChunker.partOf("v1#v")).isEqualTo(Part.VERSE);
        assertThat(VerseChunker.partOf("v1#mh0")).isEqualTo(Part.HINDI_MEANING);
        assertThat(VerseChunker.partOf("v1#eh12")).isEqualTo(Part.HINDI_EXPLANATION);
    }

    @Test
    void fallsBackToTheHindiExplanation() {
        Chaupai c = verse("Listen");
        assertThat(chunker.explanationExcerpt(c, "v1#v")).isNull();
        c.setHindiExplanation("प्रेम ही मार्ग है।");
        assertThat(chunker.explanationExcerpt(c, "v1#v")).isEqualTo("प्रेम ही मार्ग है।");
        assertThat(chunker.explanationExcerpt(c, "v1#eh0")).isEqualTo("प्रेम ही मार्ग है।");
    }
}
