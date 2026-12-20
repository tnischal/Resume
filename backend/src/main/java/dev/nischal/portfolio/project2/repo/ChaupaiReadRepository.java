package dev.nischal.portfolio.project2.repo;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.entity.enums.Language;

import java.util.List;
import java.util.Map;

/**
 * Read-only data access for verses. Services depend on this abstraction, not on MongoDB
 * (Dependency Inversion), and it exposes only the queries the app needs (Interface Segregation).
 */
public interface ChaupaiReadRepository {

    /** Lightweight rows (book id/name, chapter id/name, searchId) used to build the catalogue. */
    List<Chaupai> findCatalogRows();

    /**
     * All verses of one chapter, ascending by searchId.
     *
     * @param explanation also load this one language's (long) explanation; {@code null} when explanations are off
     */
    List<Chaupai> findChapterVerses(int bookId, int prakaranId, Language explanation);

    /**
     * Verses whose text contains the keyword (Devanagari or romanised), ascending by searchId.
     *
     * @param bookId limit to one book, or {@code null} for all books
     */
    List<Chaupai> searchVerses(String keyword, Integer bookId, int offset, int limit);

    /** Total number of verses matching {@link #searchVerses}. */
    long countSearchMatches(String keyword, Integer bookId);

    /** True when at least one verse has text in the given field (e.g. {@code gujaratiMeaning}). */
    boolean hasText(String field);

    /** Number of matching verses per bookId (books without matches are absent). */
    Map<Integer, Long> countMatchesByBook(String keyword);
}
