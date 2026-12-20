package dev.nischal.portfolio.project2.dto;

/** How many search results one book has; drives the "jump to book" buttons on the search page. */
public record BookHitCountDto(int bookId, String bookName, long count) {
}
