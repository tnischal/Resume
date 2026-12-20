package dev.nischal.portfolio.project2.service.reader.impl;

import dev.nischal.portfolio.project2.entity.enums.Language;
import dev.nischal.portfolio.project2.dto.BookDto;
import dev.nischal.portfolio.project2.dto.ChapterDto;
import dev.nischal.portfolio.project2.dto.ChapterReadingDto;
import dev.nischal.portfolio.project2.dto.VerseDto;
import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.project2.service.reader.ChaupaiMapper;
import dev.nischal.portfolio.project2.repo.ChaupaiReadRepository;
import dev.nischal.portfolio.project2.service.reader.CatalogService;
import dev.nischal.portfolio.project2.service.reader.ReadingService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class ReadingServiceImpl implements ReadingService {

    private final ChaupaiReadRepository repository;
    private final CatalogService catalogService;
    private final ChaupaiMapper mapper;

    public ReadingServiceImpl(ChaupaiReadRepository repository, CatalogService catalogService, ChaupaiMapper mapper) {
        this.repository = repository;
        this.catalogService = catalogService;
        this.mapper = mapper;
    }

    @Override
    public ChapterReadingDto readChapter(int bookId, int prakaranId, Set<Language> languages, Language explanation) {
        BookDto book = catalogService.findBook(bookId)
                .orElseThrow(() -> new NotFoundException("Book", bookId));
        ChapterDto chapter = catalogService.findChapter(bookId, prakaranId)
                .orElseThrow(() -> new NotFoundException("Chapter", prakaranId));

        // Explanations are long: only the one language asked for is read and sent.
        List<VerseDto> verses = repository.findChapterVerses(bookId, prakaranId, explanation).stream()
                .map(c -> mapper.toVerse(c, languages, explanation))
                .toList();
        List<String> codes = languages.stream().map(Enum::name).toList();
        return new ChapterReadingDto(book.bookId(), book.bookName(), chapter.prakaranId(),
                chapter.prakaranName(), codes, explanation == null ? null : explanation.name(), verses);
    }
}
