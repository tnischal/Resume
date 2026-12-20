package dev.nischal.portfolio.project3.dto.request;

import dev.nischal.portfolio.project3.entity.enums.InputKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Typed notes or the text of a file read in the browser. Audio and images go through the AI endpoints. */
public record InputRequest(InputKind kind, @Size(max = 200) String label, @NotBlank String content, @Size(max = 60) String taskKey) {
}
