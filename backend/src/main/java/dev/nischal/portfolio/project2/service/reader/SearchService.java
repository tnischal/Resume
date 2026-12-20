package dev.nischal.portfolio.project2.service.reader;

import dev.nischal.portfolio.project2.dto.SearchResultDto;

/** Keyword search over verses. */
public interface SearchService {

    /**
     * @param keyword Hindi (Devanagari) or English (romanised) text
     * @param bookId  limit results to one book, or {@code null} for all books
     * @param page    zero-based page number
     * @return matching verses (always ascending by searchId) plus match counts per book
     */
    SearchResultDto search(String keyword, Integer bookId, int page);
}
