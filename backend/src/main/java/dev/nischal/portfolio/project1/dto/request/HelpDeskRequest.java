package dev.nischal.portfolio.project1.dto.request;

import jakarta.validation.constraints.Size;

/** Help Desk reply (and optional internal note) on a ticket. */
public record HelpDeskRequest(@Size(max = 2000) String reply, @Size(max = 500) String note) {
}
