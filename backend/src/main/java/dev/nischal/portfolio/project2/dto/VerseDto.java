package dev.nischal.portfolio.project2.dto;

/**
 * A verse prepared for reading. Meanings that the reader did not select are {@code null}
 * and are never sent to the browser. {@code verse} is Devanagari; {@code verseEnglish} (Roman letters) and
 * {@code verseGujarati} are the same verse in the other two scripts (null when not yet in the database).
 * The {@code *Explanation} fields are the longer commentary shown after the meanings; at most one is filled:
 * the language the reader chose in the Explanation dropdown.
 * There is intentionally no field for the original meaning.
 */
public record VerseDto(int searchId, int chaupaiId, String verse, String verseEnglish, String verseGujarati,
                       String english, String nepali, String hindi, String gujarati,
                       String englishExplanation, String nepaliExplanation, String hindiExplanation,
                       String gujaratiExplanation) {
}
