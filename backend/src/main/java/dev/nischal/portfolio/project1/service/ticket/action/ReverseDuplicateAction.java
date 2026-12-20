package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.project1.dao.PaymentDao;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Component
public class ReverseDuplicateAction implements TicketAction {

    private final PaymentDao payments;

    public ReverseDuplicateAction(PaymentDao payments) {
        this.payments = payments;
    }

    @Override
    public Set<String> codes() {
        return Set.of("REVERSE_DUPLICATE");
    }

    @Override
    public List<String> execute(Ticket t, String actor) {
        if (t.getPaymentId() == null) return List.of("No duplicate payment on ticket");
        payments.updateStatus(payments.get(t.getPaymentId()), PaymentStatus.REFUNDED, actor);
        return List.of("Duplicate payment " + t.getPaymentId() + " reversed");
    }

    @Override
    public String customerReply(BigDecimal amount) {
        return "The duplicate charge of " + TicketAction.amount(amount)
                + " has been reversed. You'll see it drop off your statement within 3 to 5 business days. Sorry for the trouble!";
    }
}
