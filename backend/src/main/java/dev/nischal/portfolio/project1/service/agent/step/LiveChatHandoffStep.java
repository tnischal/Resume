package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.dao.AuditDao;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.ticket.TicketService;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/** If a Help Desk person is chatting with this customer, the AI stays quiet and the message goes to them. */
@Component
@Order(StepOrder.LIVE_CHAT)
class LiveChatHandoffStep implements PipelineStep {

    static final String NO_REPLY = "(No bot reply: a help desk specialist is chatting with this customer.)";

    private final TicketService tickets;
    private final AuditDao audit;

    LiveChatHandoffStep(TicketService tickets, AuditDao audit) {
        this.tickets = tickets;
        this.audit = audit;
    }

    @Override
    public void execute(AgentContext ctx) {
        tickets.liveChatOn(ctx.getConversationId()).ifPresent(t -> {
            ctx.getTrace().step("decision", "Help desk is chatting live (T-" + t.getId() + ")",
                    "AI paused: the message goes straight to the help desk specialist", StepStatus.WARN,
                    Map.of("ticketId", t.getId(), "queue", t.getQueue(), "status", t.getStatus(),
                            "why", "Help desk chose \"Continue chatting\"; the AI resumes after the ticket is accepted or rejected"));
            audit.log(ctx.getConversationId(), "agent", "LIVE_CHAT_FORWARD", "Customer message forwarded to T-" + t.getId());
            ctx.getReplyData().put("handledBy", "help desk specialist (T-" + t.getId() + ")");
            ctx.finish(NO_REPLY, "human", "LIVE_CHAT");
        });
    }
}
