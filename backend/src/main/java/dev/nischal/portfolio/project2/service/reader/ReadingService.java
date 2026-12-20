package dev.nischal.portfolio.project2.service.reader;

import dev.nischal.portfolio.project2.entity.enums.Language;
import dev.nischal.portfolio.project2.dto.ChapterReadingDto;

import java.util.Set;

/**
 * Chapter reading with a free choice of meaning languages, plus the explanation in at most one language
 * ({@code explanation} is {@code null} when the reader has explanations off).
 */
public interface ReadingService {

    ChapterReadingDto readChapter(int bookId, int prakaranId, Set<Language> languages, Language explanation);
}
