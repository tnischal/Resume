package dev.nischal.portfolio.project2.dto;

/**
 * One phrase to speak: {@code language} is a base code such as {@code hi}, {@code ne} or {@code en};
 * {@code style} is the kind of voice (only {@code female}).
 */
public record TtsRequest(String text, String language, String style) {
}
