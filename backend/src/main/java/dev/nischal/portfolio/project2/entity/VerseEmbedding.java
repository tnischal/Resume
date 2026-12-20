package dev.nischal.portfolio.project2.entity;

/**
 * The stored vector of one chunk: a verse, one of its meanings, or a passage of its explanation.
 *
 * @param chunkId  {@code <verseId>#<part>}, see {@code VerseChunker}
 * @param textHash hash of the text that was embedded, so an edited verse is embedded again
 * @param vector   unit-length embedding; null when the vectors are searched in the database and not kept in memory
 */
public record VerseEmbedding(String chunkId, String textHash, float[] vector) {

    public String verseId() {
        int suffix = chunkId.indexOf('#');
        return suffix < 0 ? chunkId : chunkId.substring(0, suffix);
    }

    public VerseEmbedding withoutVector() {
        return vector == null ? this : new VerseEmbedding(chunkId, textHash, null);
    }
}
