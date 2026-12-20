package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.entity.Chaupai;
import org.junit.jupiter.api.Test;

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
        assertThat(chunker.toChunk(verse("Listen, friends")).text())
                .contains("Book: रास", "Verse: सुणजो साथ", "Meaning: Listen, friends")
                .doesNotContain("None", "Transliteration");
    }

    @Test
    void hashChangesOnlyWhenTheTextChanges() {
        assertThat(chunker.toChunk(verse("a")).hash()).isEqualTo(chunker.toChunk(verse("a")).hash())
                .isNotEqualTo(chunker.toChunk(verse("b")).hash());
    }
}
