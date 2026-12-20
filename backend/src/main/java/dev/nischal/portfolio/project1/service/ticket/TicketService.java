package dev.nischal.portfolio.project1.service.ticket;

import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;

import java.util.List;
import java.util.Optional;

/** Ticket lifecycle shared by the AI agent (opens tickets) and the Help Desk (closes them). */
public interface TicketService {

    Ticket open(Ticket ticket);

    /** Loads a ticket that must still be OPEN. */
    Ticket getOpen(Long id);

    /** Open ticket on this conversation that a person is chatting on (the AI stays quiet meanwhile). */
    Optional<Ticket> liveChatOn(String conversationId);

    List<Ticket> list(TicketQueue queue);
}
