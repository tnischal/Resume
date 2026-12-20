package dev.nischal.portfolio.project2.service.reader.impl;

import dev.nischal.portfolio.project2.config.ReaderProperties;
import dev.nischal.portfolio.project2.dto.BookDto;
import dev.nischal.portfolio.project2.dto.BookHitCountDto;
import dev.nischal.portfolio.project2.dto.SearchHitDto;
import dev.nischal.portfolio.project2.dto.SearchResultDto;
import dev.nischal.portfolio.project2.service.reader.ChaupaiMapper;
import dev.nischal.portfolio.project2.repo.ChaupaiReadRepository;
import dev.nischal.portfolio.project2.service.reader.CatalogService;
import dev.nischal.portfolio.project2.service.reader.SearchService;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SearchServiceImpl implements SearchService {

    private final ChaupaiReadRepository repository;
    private final ChaupaiMapper mapper;
    private final CatalogService catalogService;
    private final ReaderProperties.Search settings;

    public SearchServiceImpl(ChaupaiReadRepository repository, ChaupaiMapper mapper,
                             CatalogService catalogService, ReaderProperties properties) {
        this.repository = repository;
        this.mapper = mapper;
        this.catalogService = catalogService;
        this.settings = properties.getSearch();
    }

    @Override
    public SearchResultDto search(String keyword, Integer bookId, int page) {
        String normalized = normalize(keyword);
        int pageSize = settings.getPageSize();
        int safePage = Math.max(page, 0);

        Map<Integer, Long> perBook = repository.countMatchesByBook(normalized);
        List<BookHitCountDto> books = toBookCounts(perBook);
        long allItems = books.stream().mapToLong(BookHitCountDto::count).sum();
        Integer selected = bookId != null && perBook.containsKey(bookId) ? bookId : null;
        long total = selected == null ? allItems : perBook.get(selected);

        List<SearchHitDto> hits = repository.searchVerses(normalized, selected, safePage * pageSize, pageSize)
                .stream()
                .map(mapper::toSearchHit)
                .toList();
        return new SearchResultDto(hits, safePage, pageSize, total, allItems, selected, books);
    }

    /** Per-book counts in catalogue (book) order, with the cleaned book names used in the reader. */
    private List<BookHitCountDto> toBookCounts(Map<Integer, Long> perBook) {
        List<BookHitCountDto> books = new ArrayList<>();
        for (BookDto book : catalogService.listBooks()) {
            Long count = perBook.get(book.bookId());
            if (count != null && count > 0) {
                books.add(new BookHitCountDto(book.bookId(), book.bookName(), count));
            }
        }
        return books;
    }

    private String normalize(String keyword) {
        if (keyword == null) {
            throw new IllegalArgumentException("Please type a word to search.");
        }
        String text = Normalizer.normalize(keyword, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
        int length = text.codePointCount(0, text.length());
        if (length < settings.getMinKeywordLength()) {
            throw new IllegalArgumentException(
                    "Please type at least " + settings.getMinKeywordLength() + " characters.");
        }
        if (length > settings.getMaxKeywordLength()) {
            throw new IllegalArgumentException(
                    "Please type at most " + settings.getMaxKeywordLength() + " characters.");
        }
        return text;
    }
}
