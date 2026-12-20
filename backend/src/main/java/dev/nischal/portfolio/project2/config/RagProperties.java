package dev.nischal.portfolio.project2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * "Ask the scripture" settings ({@code app.p2.rag.*}).
 *
 * @param topK              how many chaupais are retrieved for one question
 * @param autoIndex         embed new or changed verses in the background when the app starts
 * @param collection        MongoDB collection that stores the vectors
 * @param vectorSearch      {@code atlas}: Atlas Vector Search, falling back to memory when unavailable; {@code memory}
 * @param atlasIndex        name of the Atlas Vector Search index on {@code collection}
 * @param atlasExact        exact (ENN) search over every chunk instead of the approximate HNSW index; at about 110,000
 *                          chunks it is still fast, and its top 10 is exactly the true top 10
 * @param storageLimitMb    the database quota (512 on the Atlas free tier); indexing stops before passing 90% of it.
 *                          0 turns the check off
 * @param batchSize         chunks embedded per API call
 * @param maxQuestionLength longest question accepted, in characters
 * @param maxAnswerTokens   output budget for the answer
 */
@ConfigurationProperties(prefix = "app.p2.rag")
public record RagProperties(int topK, boolean autoIndex, String collection, String vectorSearch, String atlasIndex,
                            boolean atlasExact, int storageLimitMb, int batchSize, int maxQuestionLength, int maxAnswerTokens) {
}
