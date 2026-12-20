package dev.nischal.portfolio.common.llm;

import java.util.List;

/** Port to an embedding model: turns text into vectors whose closeness means "similar in meaning". */
public interface EmbeddingClient {

    /** True when an API key is configured. */
    boolean available();

    /** Identifies the vector space (model and size). Vectors from different spaces can't be compared. */
    String space();

    /**
     * One unit-length vector per text, in the same order.
     *
     * @throws dev.nischal.portfolio.common.exception.ServiceUnavailableException no key, or the API kept failing
     */
    EmbeddingResult embed(List<String> texts);
}
