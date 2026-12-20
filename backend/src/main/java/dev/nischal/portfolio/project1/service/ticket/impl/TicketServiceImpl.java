package dev.nischal.portfolio.project1.service.ticket.impl;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.project1.dao.TicketDao;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.ticket.TicketService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TicketServiceImpl implements TicketService {

    private final TicketDao tickets;

    public TicketServiceImpl(TicketDao tickets) {
        this.tickets = tickets;
    }

    @Override
    public Ticket open(Ticket ticket) {
        return tickets.open(ticket);
    }

    @Override
    public Ticket getOpen(Long id) {
        Ticket t = tickets.get(id);
        if (!t.isOpen()) throw new BusinessRuleException("Ticket T-" + id + " is already " + t.getStatus());
        return t;
    }

    @Override
    public Optional<Ticket> liveChatOn(String conversationId) {
        return tickets.liveChatOn(conversationId);
    }

    @Override
    public List<Ticket> list(TicketQueue queue) {
        return tickets.latestFirst(queue);
    }
}
