package dev.nischal.portfolio.project3.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The company standards profile after the BA reviewed and edited it. */
public record StandardsRequest(@NotNull @Size(max = 30_000) String markdown) {
}
