package dev.nischal.portfolio.common.exception;

/** Error body returned by every API endpoint: {@code {"error": "..."}}. */
public record ApiError(String error) {
}
