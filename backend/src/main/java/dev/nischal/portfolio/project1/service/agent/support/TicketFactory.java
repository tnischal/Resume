package dev.nischal.portfolio.project1.service.agent.support;

import dev.nischal.portfolio.common.util.Text;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import dev.nischal.portfolio.project1.service.ticket.TicketService;
import dev.nischal.portfolio.project1.service.ticket.action.TicketActionRegistry;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** Builds the ticket the AI hands to a team: summary, root cause, risk breakdown and a draft reply. */
@Component
public class TicketFactory {

    static final String DUPLICATE_REVERSAL = "REVERSE_DUPLICATE";
    private static final int SUMMARY_QUOTE_LENGTH = 160;

    private final TicketService tickets;
    private final TicketActionRegistry actions;

    public TicketFactory(TicketService tickets, TicketActionRegistry actions) {
        this.tickets = tickets;
        this.actions = actions;
    }

    public Ticket open(AgentContext ctx, TicketQueue queue) {
        Outcome out = ctx.getOutcome();
        Customer customer = ctx.getCustomer();
        boolean reversalTicket = queue == TicketQueue.HELP_DESK && out.isAlsoHelpDesk();
        String action = reversalTicket ? DUPLICATE_REVERSAL : out.getSuggestedAction();

        Ticket t = new Ticket();
        t.setConversationId(ctx.getConversationId());
        t.setCustomerId(customer.getId());
        t.setOrderId(ctx.getOrder() == null ? null : ctx.getOrder().getId());
        t.setQueue(queue);
        t.setPriority(reversalTicket ? Priority.HIGH : out.getPriority());
        t.setIntent(ctx.getNlu().intent());
        t.setSummary(customer.getName() + " (" + Text.humanize(ctx.getNlu().intent()) + "): \""
                + Text.abbreviate(ctx.getMaskedText(), SUMMARY_QUOTE_LENGTH) + "\"");
        t.setRootCause(out.getRootCause());
        t.setSuggestedAction(action);
        t.setAmount(out.getAmount());
        t.setTrustScore(customer.getTrustScore());
        t.setSuggestedReply(actions.forCode(action).customerReply(out.getAmount()));
        if (out.getRisk() != null) {
            t.setRiskScore(out.getRisk().score());
            t.setRiskBreakdown(out.getRisk().signals().stream()
                    .map(s -> (s.points() >= 0 ? "+" : "") + s.points() + " " + s.label()).collect(Collectors.joining("\n")));
        }
        t.setRefundId(out.getRefundId());
        t.setPaymentId(out.getDuplicatePaymentId());
        return tickets.open(t);
    }
}
