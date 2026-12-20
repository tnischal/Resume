package dev.nischal.portfolio.project3.dto.response;

import java.util.List;

/**
 * The end of a run. NEEDS_INPUT: the agent paused with questions for the BA (human in the loop); answering resumes the
 * same run. COMPLETED: the artifact is saved.
 */
public record RunResult(Status status, Long runId, List<ClarificationDto> questions, List<String> assumptions,
                        ArtifactDto artifact, RunUsage usage) {

    public enum Status { NEEDS_INPUT, COMPLETED }
}
