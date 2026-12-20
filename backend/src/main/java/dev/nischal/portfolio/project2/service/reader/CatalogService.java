package dev.nischal.portfolio.project2.service.reader;

import dev.nischal.portfolio.project2.dto.BookDto;
import dev.nischal.portfolio.project2.dto.ChapterDto;

import java.util.List;
import java.util.Optional;

/** Books and their chapters. */
public interface CatalogService {

    List<BookDto> listBooks();

    List<ChapterDto> listChapters(int bookId);

    Optional<BookDto> findBook(int bookId);

    Optional<ChapterDto> findChapter(int bookId, int prakaranId);
}
