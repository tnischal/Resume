package dev.nischal.portfolio.project1.dto.response;

import dev.nischal.portfolio.project1.dto.DbChange;
import dev.nischal.portfolio.project1.entity.Ticket;

import java.util.List;

/** Outcome of a Help Desk action: the ticket, what ran, and the DB diff. */
public record HelpDeskResult(Ticket ticket, List<String> actions, List<DbChange> dbChanges) {
}
