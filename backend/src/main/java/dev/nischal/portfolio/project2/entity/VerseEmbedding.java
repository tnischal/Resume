package dev.nischal.portfolio.project2.entity;

/**
 * The stored vector of one verse.
 *
 * @param verseId  id of the chaupai document
 * @param textHash hash of the text that was embedded, so an edited verse is embedded again
 * @param vector   unit-length embedding
 */
public record VerseEmbedding(String verseId, String textHash, float[] vector) {
}
