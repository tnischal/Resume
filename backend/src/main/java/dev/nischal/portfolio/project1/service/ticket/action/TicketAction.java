package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.entity.Ticket;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * What happens when Help Desk accepts a ticket. Each suggested action code (APPROVE_REFUND, RESHIP...)
 * is one implementation, so a new action is a new class: nothing else changes (open/closed principle).
 */
public interface TicketAction {

    /** Suggested-action codes this strategy handles. */
    Set<String> codes();

    /** Runs the action; returns human-readable lines for the playground. */
    List<String> execute(Ticket ticket, String actor);

    /** The reply the AI drafts for Help Desk to send once this action is done. */
    String customerReply(BigDecimal amount);

    static String amount(BigDecimal amount) {
        return amount == null ? "" : Money.usd(amount);
    }
}
