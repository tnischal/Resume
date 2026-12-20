package dev.nischal.portfolio.project3.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The BA's own edit of an artifact; saved as a new version. */
public record ArtifactEditRequest(@NotBlank @Size(max = 200_000) String content, @Size(max = 200) String note) {
}
