package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** A stuck or failed refund is pushed back into processing. */
@Component
public class RetryRefundAction implements TicketAction {

    private final RefundDao refunds;

    public RetryRefundAction(RefundDao refunds) {
        this.refunds = refunds;
    }

    @Override
    public Set<String> codes() {
        return Set.of("RETRY_REFUND", "CHECK_REFUND");
    }

    @Override
    public List<String> execute(Ticket t, String actor) {
        if (t.getRefundId() == null) return List.of("No refund on ticket");
        refunds.updateStatus(refunds.get(t.getRefundId()), RefundStatus.PROCESSING, null, actor);
        return List.of("Refund " + t.getRefundId() + " retried -> PROCESSING");
    }

    @Override
    public String customerReply(BigDecimal amount) {
        return ReleaseReturnRefundAction.RELEASED.formatted(TicketAction.amount(amount));
    }
}
