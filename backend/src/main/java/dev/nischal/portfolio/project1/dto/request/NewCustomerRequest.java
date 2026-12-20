package dev.nischal.portfolio.project1.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Data admin: add a customer. */
public record NewCustomerRequest(@NotBlank @Size(max = 60) String name, @Min(0) @Max(3650) int accountAgeDays) {
}
