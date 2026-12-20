package dev.nischal.portfolio.project2.dto.rag;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One retrieved chaupai. The meanings and explanation are for the LLM only; the page shows the verse and its location.
 *
 * @param number      how the answer cites it: [1], [2]...
 * @param explanation the longer commentary, or the part of it closest to the question; null when the verse has none
 */
@JsonIgnoreProperties({"transliteration", "englishMeaning", "hindiMeaning", "nepaliMeaning", "explanation"})
public record SourceVerse(int number, double score, int bookId, String bookName, int prakaranId, String prakaranName,
                          int chaupaiId, String verse, String transliteration,
                          String englishMeaning, String hindiMeaning, String nepaliMeaning, String explanation) {
}
