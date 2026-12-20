package dev.nischal.portfolio.project1.service.agent.support;

import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.Audience;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import dev.nischal.portfolio.project1.service.ticket.NotificationService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Tells the right people about a new ticket, per queue (Help Desk, Warehouse, Engineering + Manager, Fraud). */
@Component
public class EscalationNotifier {

    private final NotificationService notifications;
    private final TicketFactory tickets;
    private final CustomerDao customers;

    public EscalationNotifier(NotificationService notifications, TicketFactory tickets, CustomerDao customers) {
        this.notifications = notifications;
        this.tickets = tickets;
        this.customers = customers;
    }

    /** Returns extra action lines for the trace. */
    public List<String> notifyFor(AgentContext ctx, Ticket t) {
        Outcome out = ctx.getOutcome();
        List<String> done = new ArrayList<>();
        switch (t.getQueue()) {
            case HELP_DESK -> notifications.notify(Audience.HELP_DESK, "help-desk queue",
                    "New " + out.getPriority() + " ticket T-" + t.getId(), t.getSummary(), t.getId(), out.getPriority());
            case WAREHOUSE -> {
                notifications.notify(Audience.WAREHOUSE, "warehouse ops channel", "Scan return for order #" + t.getOrderId(),
                        out.getRootCause(), t.getId(), out.getPriority());
                notifications.notify(Audience.HELP_DESK, "help-desk queue", "FYI: warehouse escalation T-" + t.getId(),
                        out.getRootCause(), t.getId(), Priority.LOW);
            }
            case ENGINEERING -> {
                notifications.notify(Audience.ENGINEERING, "#eng-oncall + Jira", "Bug: " + out.getRule(),
                        "Root cause: " + out.getRootCause() + "\nOrder: #" + t.getOrderId() + "\nConversation: " + ctx.getConversationId(),
                        t.getId(), out.getPriority());
                notifications.notify(Audience.MANAGER, "email + Slack DM", "Engineering bug affecting a customer (" + out.getPriority() + ")",
                        out.getRootCause() + ". Ticket T-" + t.getId() + " assigned to on-call.", t.getId(), out.getPriority());
                done.add("Engineering + manager notified");
                if (out.isAlsoHelpDesk()) {
                    Ticket hd = tickets.open(ctx, TicketQueue.HELP_DESK);
                    notifications.notify(Audience.HELP_DESK, "help-desk queue", "Approve duplicate-charge reversal T-" + hd.getId(),
                            hd.getSummary(), hd.getId(), Priority.HIGH);
                    done.add("Help Desk ticket T-" + hd.getId() + " to approve the reversal");
                }
            }
            case FRAUD -> {
                notifications.notify(Audience.FRAUD, "trust & safety queue",
                        "Suspicious refund attempt (risk " + (out.getRisk() == null ? "-" : out.getRisk().score()) + ")",
                        ctx.getCustomer().getName() + ": " + out.getRootCause(), t.getId(), out.getPriority());
                if (customers.setFlagged(ctx.getCustomer(), true)) done.add("Account flagged for Trust & Safety");
            }
        }
        return done;
    }
}
