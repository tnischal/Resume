package dev.nischal.portfolio.project2.service.reader.impl;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.dto.BookDto;
import dev.nischal.portfolio.project2.dto.ChapterDto;
import dev.nischal.portfolio.project2.repo.ChaupaiReadRepository;
import dev.nischal.portfolio.project2.service.reader.Catalog;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Builds the {@link Catalog} from MongoDB once and keeps it in memory (books and chapters never change at runtime).
 * Books are ordered by bookId, chapters by prakaranId.
 */
@Component
public class CatalogLoader {

    private final ChaupaiReadRepository repository;
    private volatile Catalog cached;

    public CatalogLoader(ChaupaiReadRepository repository) {
        this.repository = repository;
    }

    public Catalog load() {
        Catalog current = cached;
        if (current != null) return current;
        synchronized (this) {
            if (cached == null) cached = build();
            return cached;
        }
    }

    private Catalog build() {
        Map<Integer, String> bookNames = new TreeMap<>();
        Map<Integer, Map<Integer, String>> chapterNames = new TreeMap<>();
        Map<Integer, Map<Integer, Integer>> verseCounts = new TreeMap<>();

        for (Chaupai row : repository.findCatalogRows()) {
            if (row.getBookId() == null || row.getPrakaranId() == null || row.getPrakaranId() < 1) {
                continue;
            }
            bookNames.putIfAbsent(row.getBookId(), clean(row.getBookName()));
            chapterNames.computeIfAbsent(row.getBookId(), k -> new TreeMap<>())
                    .putIfAbsent(row.getPrakaranId(), clean(row.getPrakaranName()));
            verseCounts.computeIfAbsent(row.getBookId(), k -> new TreeMap<>())
                    .merge(row.getPrakaranId(), 1, Integer::sum);
        }

        List<BookDto> books = new ArrayList<>();
        bookNames.forEach((id, name) -> books.add(new BookDto(id, name)));
        books.sort(Comparator.comparingInt(BookDto::bookId));

        Map<Integer, List<ChapterDto>> chapters = new LinkedHashMap<>();
        chapterNames.forEach((bookId, byId) -> {
            List<ChapterDto> list = new ArrayList<>();
            Map<Integer, Integer> counts = verseCounts.get(bookId);
            byId.forEach((prakaranId, name) -> list.add(new ChapterDto(bookId, prakaranId, name, counts.get(prakaranId))));
            chapters.put(bookId, List.copyOf(list));
        });
        return new Catalog(books, chapters);
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip().replaceAll("\\s+", " ");
    }
}
