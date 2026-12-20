package dev.nischal.portfolio.project2.dto;

import java.util.List;

/**
 * The content of one chapter for the reading view. {@code explanation} is the language code of the explanation
 * the verses carry (e.g. "HI"), or {@code null} when none was asked for.
 */
public record ChapterReadingDto(int bookId, String bookName, int prakaranId, String prakaranName,
                                List<String> languages, String explanation, List<VerseDto> verses) {
}
