package dev.nischal.portfolio.project1.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Help Desk sets a customer's Trust Score by hand, with a reason. */
public record TrustOverrideRequest(@Min(0) @Max(100) int score, @NotBlank @Size(max = 200) String note) {
}
