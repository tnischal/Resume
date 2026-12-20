package dev.nischal.portfolio.project2.dto.rag;

import java.util.List;

/**
 * @param answer  the model's answer, or {@code null} when it could not be written (the verses are still returned)
 * @param cited   numbers of the verses the answer cites
 * @param sources the retrieved verses, best match first
 */
public record AskAnswer(String answer, List<Integer> cited, List<SourceVerse> sources,
                        String model, long tokens, double costUsd, long totalMs) {
}
