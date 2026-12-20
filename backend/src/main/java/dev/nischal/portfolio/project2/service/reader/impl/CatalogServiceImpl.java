package dev.nischal.portfolio.project2.service.reader.impl;

import dev.nischal.portfolio.project2.dto.BookDto;
import dev.nischal.portfolio.project2.dto.ChapterDto;
import dev.nischal.portfolio.project2.service.reader.CatalogService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CatalogServiceImpl implements CatalogService {

    private final CatalogLoader catalogLoader;

    public CatalogServiceImpl(CatalogLoader catalogLoader) {
        this.catalogLoader = catalogLoader;
    }

    @Override
    public List<BookDto> listBooks() {
        return catalogLoader.load().books();
    }

    @Override
    public List<ChapterDto> listChapters(int bookId) {
        return catalogLoader.load().chaptersOf(bookId);
    }

    @Override
    public Optional<BookDto> findBook(int bookId) {
        return listBooks().stream().filter(b -> b.bookId() == bookId).findFirst();
    }

    @Override
    public Optional<ChapterDto> findChapter(int bookId, int prakaranId) {
        return listChapters(bookId).stream().filter(c -> c.prakaranId() == prakaranId).findFirst();
    }
}
