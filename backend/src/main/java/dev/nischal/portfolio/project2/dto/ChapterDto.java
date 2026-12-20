package dev.nischal.portfolio.project2.dto;

/** A chapter (prakaran) shown in the chapter list. {@code verseCount} is the number of chaupais in it. */
public record ChapterDto(int bookId, int prakaranId, String prakaranName, int verseCount) {
}
