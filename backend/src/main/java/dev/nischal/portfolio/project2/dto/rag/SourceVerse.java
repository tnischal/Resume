package dev.nischal.portfolio.project2.dto.rag;

/** One retrieved chaupai. {@code number} is how the answer cites it: [1], [2]... */
public record SourceVerse(int number, double score, int bookId, String bookName, int prakaranId, String prakaranName,
                          int chaupaiId, String verse, String transliteration,
                          String englishMeaning, String hindiMeaning, String nepaliMeaning) {
}
