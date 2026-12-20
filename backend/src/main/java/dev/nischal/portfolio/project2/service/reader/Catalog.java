package dev.nischal.portfolio.project2.service.reader;

import dev.nischal.portfolio.project2.dto.BookDto;
import dev.nischal.portfolio.project2.dto.ChapterDto;

import java.util.List;
import java.util.Map;

/** Immutable snapshot of all books and chapters, in reading order. */
public record Catalog(List<BookDto> books, Map<Integer, List<ChapterDto>> chaptersByBook) {

    public Catalog {
        books = List.copyOf(books);
        chaptersByBook = Map.copyOf(chaptersByBook);
    }

    public List<ChapterDto> chaptersOf(int bookId) {
        return chaptersByBook.getOrDefault(bookId, List.of());
    }
}
