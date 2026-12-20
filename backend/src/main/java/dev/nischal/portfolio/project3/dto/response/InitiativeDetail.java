package dev.nischal.portfolio.project3.dto.response;

import java.util.List;

/** Everything stored under an initiative: the memory every later task can build on. */
public record InitiativeDetail(InitiativeDto initiative, List<InputDto> inputs, List<ArtifactSummary> artifacts,
                               List<ClarificationDto> clarifications) {
}
