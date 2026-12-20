package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.dao.AuditDao;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import dev.nischal.portfolio.project1.service.agent.support.EscalationNotifier;
import dev.nischal.portfolio.project1.service.agent.support.TicketFactory;
import dev.nischal.portfolio.project1.service.store.OrderLifecycleService;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Side effects of the decision: auto refund, ticket for the right team, notifications, audit. */
@Component
@Order(StepOrder.ACTIONS)
class ActionStep implements PipelineStep {

    private final OrderLifecycleService store;
    private final TicketFactory tickets;
    private final EscalationNotifier notifier;
    private final AuditDao audit;

    ActionStep(OrderLifecycleService store, TicketFactory tickets, EscalationNotifier notifier, AuditDao audit) {
        this.store = store;
        this.tickets = tickets;
        this.notifier = notifier;
        this.audit = audit;
    }

    @Override
    public void execute(AgentContext ctx) {
        Outcome out = ctx.getOutcome();
        List<String> done = new ArrayList<>();
        if (out.isAutoRefund() && ctx.getOrder() != null) {
            Refund r = store.approveRefund(ctx.getOrder().getId(), out.getAmount(),
                    "Auto-approved by risk engine (" + ctx.getNlu().intent() + ")", "agent");
            done.add("Refund " + r.getId() + " approved: " + Money.usd(out.getAmount()));
        }
        if (out.isEscalated()) {
            Ticket t = tickets.open(ctx, out.getQueue());
            done.add("Ticket T-" + t.getId() + " opened in " + out.getQueue() + " (" + out.getPriority() + ")");
            // Denials don't reveal an internal (fraud) case reference to the requester.
            if (!out.isDenial()) out.appendToDraft(" Reference: T-" + t.getId() + ".");
            done.addAll(notifier.notifyFor(ctx, t));
        }
        audit.log(ctx.getConversationId(), "agent", "DECISION", out.getDecision() + " | " + out.getRootCause());
        ctx.setActions(done);
        ctx.getTrace().step("actions", "Actions executed", done.isEmpty() ? "No side effects" : String.join("; ", done),
                StepStatus.OK, Map.of("actions", done));
    }
}
