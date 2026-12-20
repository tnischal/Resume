package dev.nischal.portfolio.project3.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** The BA's details. Role level is derived from years of experience. */
public record ProfileRequest(
        @NotBlank @Size(max = 120) String name,
        @PositiveOrZero @DecimalMax("50") double yearsExperience,
        @Size(max = 120) String jobTitle,
        @NotBlank @Size(max = 160) String company,
        @Size(max = 120) String industry,
        @Size(max = 120) String region,
        @Size(max = 60) String methodology,
        @Size(max = 500) String tools,
        @Size(max = 2000) String notes) {
}
