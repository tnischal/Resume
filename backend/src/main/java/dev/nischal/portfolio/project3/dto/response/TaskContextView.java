package dev.nischal.portfolio.project3.dto.response;

import java.util.List;
import java.util.Map;

/**
 * What a task would build on in this initiative, so the BA only adds what is new.
 *
 * @param suggestedArtifactIds artifacts of the tasks this one builds on (pre-ticked in the UI)
 * @param answeredQuestions    answers from earlier tasks that will be reused
 * @param previousFields       latest value the BA gave for each field key in this initiative, to pre-fill the form
 */
public record TaskContextView(String taskKey, List<ArtifactSummary> artifacts, List<Long> suggestedArtifactIds,
                              List<InputDto> inputs, int answeredQuestions, Map<String, String> previousFields) {
}
