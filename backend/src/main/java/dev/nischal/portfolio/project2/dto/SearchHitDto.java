package dev.nischal.portfolio.project2.dto;

/** One search result: the verse plus where it lives. */
public record SearchHitDto(int searchId, String verse, String verseEnglish, String verseGujarati,
                           String bookName, int prakaranId, int chaupaiId) {
}
