package dev.nischal.portfolio.project1.service.ticket;

import dev.nischal.portfolio.project1.dto.response.HelpDeskResult;

/**
 * Human in the loop. A Help Desk person works an AI-opened ticket in three ways:
 * keep chatting with the customer (default), accept (runs the suggested action) or reject.
 */
public interface HelpDeskService {

    /** "Continue chatting": message the customer, keep the ticket open, pause the AI on that conversation. */
    HelpDeskResult message(Long ticketId, String text, String actor);

    /** Runs the ticket's suggested action, closes it as APPROVED and sends the final reply. */
    HelpDeskResult approve(Long ticketId, String reply, String actor);

    /** Closes the ticket as REJECTED without running the action; the reply is optional. */
    HelpDeskResult reject(Long ticketId, String reply, String note, String actor);
}
