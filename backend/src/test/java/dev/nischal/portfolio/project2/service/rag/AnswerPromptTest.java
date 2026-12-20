package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.dto.rag.SourceVerse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerPromptTest {

    private final List<SourceVerse> verses = List.of(new SourceVerse(1, 0.6, 1, "रास", 2, "प्रकरण", 3, "सुणजो साथ", null,
            "Listen, friends.", "सुनो, साथियो।", null, "The soul is asked to wake up."));

    @Test
    void givesTheModelTheMeaningAndExplanationOfEachChaupai() {
        assertThat(AnswerPrompt.user("What wakes the soul?", verses))
                .contains("[1] रास, chapter 2", "सुणजो साथ", "Meaning: Listen, friends.", "Explanation: The soul is asked to wake up.")
                .doesNotContain("सुनो, साथियो");   // same as the English meaning; not needed for an English question
        assertThat(AnswerPrompt.SYSTEM).contains("mainly from the Meaning and Explanation");
    }

    @Test
    void addsTheHindiMeaningForAQuestionInDevanagari() {
        assertThat(AnswerPrompt.user("आत्मा कैसे जागती है?", verses)).contains("अर्थ: सुनो, साथियो।");
    }
}
