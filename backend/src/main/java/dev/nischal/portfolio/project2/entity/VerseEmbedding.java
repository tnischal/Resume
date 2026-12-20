package dev.nischal.portfolio.project2.entity;

/**
 * The stored vector of one chunk. A verse has a main chunk, whose id is the verse id, and may have more for its long
 * explanation, whose ids are the verse id, {@code #} and a suffix.
 *
 * @param chunkId  id of the chunk
 * @param textHash hash of the text that was embedded, so an edited verse is embedded again
 * @param vector   unit-length embedding
 */
public record VerseEmbedding(String chunkId, String textHash, float[] vector) {

    public String verseId() {
        int suffix = chunkId.indexOf('#');
        return suffix < 0 ? chunkId : chunkId.substring(0, suffix);
    }
}
