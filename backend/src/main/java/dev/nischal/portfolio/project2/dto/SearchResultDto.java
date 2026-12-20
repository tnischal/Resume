package dev.nischal.portfolio.project2.dto;

import java.util.List;

/**
 * One page of search results plus the per-book breakdown of all matches.
 *
 * @param items      the verses on this page
 * @param page       zero-based page number
 * @param pageSize   results per page
 * @param totalItems matches in the current selection (one book, or all books)
 * @param allItems   matches across all books
 * @param book       the selected book id, or {@code null} for all books
 * @param books      match counts per book, in book order
 */
public record SearchResultDto(List<SearchHitDto> items, int page, int pageSize, long totalItems,
                              long allItems, Integer book, List<BookHitCountDto> books) {
}
