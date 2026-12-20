package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.service.store.OrderLifecycleService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Component
public class ApproveRefundAction implements TicketAction {

    private final OrderLifecycleService store;

    public ApproveRefundAction(OrderLifecycleService store) {
        this.store = store;
    }

    @Override
    public Set<String> codes() {
        return Set.of("APPROVE_REFUND");
    }

    @Override
    public List<String> execute(Ticket t, String actor) {
        if (t.getOrderId() == null || t.getAmount() == null) return List.of("No order or amount on ticket; nothing refunded");
        store.approveRefund(t.getOrderId(), t.getAmount(), "Approved by " + actor + " (T-" + t.getId() + ")", actor);
        return List.of("Refund " + TicketAction.amount(t.getAmount()) + " approved on order #" + t.getOrderId());
    }

    @Override
    public String customerReply(BigDecimal amount) {
        return "Thanks for your patience. I've reviewed your case and approved a refund of " + TicketAction.amount(amount)
                + ". It will reach your original payment method within 3 to 5 business days.";
    }
}
