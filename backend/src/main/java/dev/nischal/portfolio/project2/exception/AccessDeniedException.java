package dev.nischal.portfolio.project2.exception;

/** The content request did not pass the anti-scraping checks. */
public class AccessDeniedException extends RuntimeException {
    public AccessDeniedException(String message) {
        super(message);
    }
}
