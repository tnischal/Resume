package dev.nischal.portfolio.project1.api;

import dev.nischal.portfolio.project1.dto.request.HelpDeskRequest;
import dev.nischal.portfolio.project1.dto.response.HelpDeskResult;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.ticket.HelpDeskService;
import dev.nischal.portfolio.project1.service.ticket.TicketService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Help Desk (human in the loop): continue chatting, approve or reject a ticket the agent escalated. */
@RestController
@RequestMapping("/api/p1/tickets")
public class HelpDeskController {

    private static final String AGENT = "help-desk-agent";

    private final TicketService tickets;
    private final HelpDeskService helpDesk;

    public HelpDeskController(TicketService tickets, HelpDeskService helpDesk) {
        this.tickets = tickets;
        this.helpDesk = helpDesk;
    }

    @GetMapping
    public List<Ticket> list(@RequestParam(required = false) TicketQueue queue) {
        return tickets.list(queue);
    }

    @PostMapping("/{id}/message")
    public HelpDeskResult message(@PathVariable Long id, @Valid @RequestBody HelpDeskRequest r) {
        return helpDesk.message(id, r.reply(), AGENT);
    }

    @PostMapping("/{id}/approve")
    public HelpDeskResult approve(@PathVariable Long id, @Valid @RequestBody HelpDeskRequest r) {
        return helpDesk.approve(id, r.reply(), AGENT);
    }

    @PostMapping("/{id}/reject")
    public HelpDeskResult reject(@PathVariable Long id, @Valid @RequestBody HelpDeskRequest r) {
        return helpDesk.reject(id, r.reply(), r.note(), AGENT);
    }
}
