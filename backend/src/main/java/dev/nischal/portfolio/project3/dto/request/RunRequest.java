package dev.nischal.portfolio.project3.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/**
 * One press of "Generate".
 *
 * @param fields               values for the task's own inputs
 * @param artifactIds          earlier artifacts of the initiative to build on
 * @param inputIds             evidence items to use (notes, transcripts, image text, files)
 * @param includeAnswers       reuse every answer the BA gave in this initiative
 * @param regenerateArtifactId write a new version of this artifact instead of a new artifact
 * @param skipQuestions        draft right away; unknowns become open questions in the document
 * @param instructions         extra one-off instructions ("make it shorter", "focus on mobile")
 */
public record RunRequest(@NotBlank String taskKey, Map<String, String> fields, List<Long> artifactIds, List<Long> inputIds,
                         Boolean includeAnswers, Long regenerateArtifactId, boolean skipQuestions,
                         @Size(max = 2000) String instructions) {

    public RunRequest {
        fields = fields == null ? Map.of() : Map.copyOf(fields);
        artifactIds = artifactIds == null ? List.of() : List.copyOf(artifactIds);
        inputIds = inputIds == null ? List.of() : List.copyOf(inputIds);
        includeAnswers = includeAnswers == null || includeAnswers;
        instructions = instructions == null ? "" : instructions;
    }

    /** The same request with these field values. */
    public RunRequest withFields(Map<String, String> newFields) {
        return new RunRequest(taskKey, newFields, artifactIds, inputIds, includeAnswers, regenerateArtifactId, skipQuestions, instructions);
    }
}
