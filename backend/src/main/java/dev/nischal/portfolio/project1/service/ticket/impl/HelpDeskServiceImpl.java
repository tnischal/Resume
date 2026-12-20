package dev.nischal.portfolio.project1.service.ticket.impl;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.common.util.Text;
import dev.nischal.portfolio.project1.dao.AuditDao;
import dev.nischal.portfolio.project1.dao.ChangeTracker;
import dev.nischal.portfolio.project1.dao.ChatDao;
import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dao.TicketDao;
import dev.nischal.portfolio.project1.dto.response.HelpDeskResult;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.Audience;
import dev.nischal.portfolio.project1.entity.enums.ChatRole;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.entity.enums.TicketStatus;
import dev.nischal.portfolio.project1.service.ticket.HelpDeskService;
import dev.nischal.portfolio.project1.service.ticket.NotificationService;
import dev.nischal.portfolio.project1.service.ticket.TicketService;
import dev.nischal.portfolio.project1.service.ticket.action.TicketActionRegistry;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Service
public class HelpDeskServiceImpl implements HelpDeskService {

    private final TicketService tickets;
    private final TicketDao ticketDao;
    private final TicketActionRegistry actions;
    private final CustomerDao customers;
    private final ChatDao chat;
    private final NotificationService notifications;
    private final AuditDao audit;
    private final ChangeTracker tracker;

    public HelpDeskServiceImpl(TicketService tickets, TicketDao ticketDao, TicketActionRegistry actions, CustomerDao customers,
                               ChatDao chat, NotificationService notifications, AuditDao audit, ChangeTracker tracker) {
        this.tickets = tickets;
        this.ticketDao = ticketDao;
        this.actions = actions;
        this.customers = customers;
        this.chat = chat;
        this.notifications = notifications;
        this.audit = audit;
        this.tracker = tracker;
    }

    @Override
    public HelpDeskResult message(Long ticketId, String text, String actor) {
        if (Text.isBlank(text)) throw new IllegalArgumentException("Message is empty");
        return tracked(ticketId, t -> {
            if (t.getConversationId() == null) {
                throw new BusinessRuleException("Ticket T-" + ticketId + " has no conversation to reply to");
            }
            List<String> done = new ArrayList<>();
            if (!t.isLiveChat()) done.add("Help desk joined the chat; AI paused for this conversation");
            ticketDao.markLiveChat(t);
            postToCustomer(t, text.strip());
            done.add("Message posted to customer chat; ticket stays OPEN");
            audit.log(t.getConversationId(), actor, "HELP_DESK_MESSAGE", "T-" + t.getId());
            return done;
        });
    }

    @Override
    public HelpDeskResult approve(Long ticketId, String reply, String actor) {
        return tracked(ticketId, t -> {
            List<String> done = new ArrayList<>(actions.forCode(t.getSuggestedAction()).execute(t, actor));
            ticketDao.close(t, TicketStatus.APPROVED, "Approved by " + actor);
            if (postToCustomer(t, reply)) done.add("Reply posted to customer chat");
            audit.log(t.getConversationId(), actor, "TICKET_APPROVED", "T-" + t.getId() + " " + t.getSuggestedAction());
            return done;
        });
    }

    @Override
    public HelpDeskResult reject(Long ticketId, String reply, String note, String actor) {
        return tracked(ticketId, t -> {
            List<String> done = new ArrayList<>();
            if (t.getQueue() == TicketQueue.FRAUD) {
                customers.setFlagged(customers.get(t.getCustomerId()), false);
                done.add("Fraud suspicion cleared; account unflagged");
                notifications.notify(Audience.HELP_DESK, "help-desk queue", "Fraud cleared for T-" + t.getId(),
                        "Fraud team cleared the customer. Handle as a normal request.", t.getId(), Priority.MEDIUM);
            }
            ticketDao.close(t, TicketStatus.REJECTED, Text.isBlank(note) ? "Rejected by " + actor : note);
            if (postToCustomer(t, reply)) done.add("Reply posted to customer chat");
            audit.log(t.getConversationId(), actor, "TICKET_REJECTED", "T-" + t.getId());
            return done;
        });
    }

    /** Loads the open ticket, runs the work, and returns it with the DB diff it produced. */
    private HelpDeskResult tracked(Long ticketId, Function<Ticket, List<String>> work) {
        tracker.start();
        Ticket t = tickets.getOpen(ticketId);
        List<String> done = work.apply(t);
        return new HelpDeskResult(t, done, tracker.drain());
    }

    private boolean postToCustomer(Ticket t, String text) {
        if (t.getConversationId() == null || Text.isBlank(text)) return false;
        chat.append(t.getConversationId(), t.getCustomerId(), ChatRole.AGENT, text);
        return true;
    }
}
