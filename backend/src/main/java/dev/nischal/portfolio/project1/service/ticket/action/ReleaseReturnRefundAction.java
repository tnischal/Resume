package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/** Warehouse scans the returned parcel in, which releases the refund and closes the return. */
@Component
public class ReleaseReturnRefundAction implements TicketAction {

    static final String RELEASED = "Good news: your refund of %s has now been released and should reach you within 3 to 5 business days.";

    private final ShipmentDao shipments;
    private final RefundDao refunds;
    private final OrderDao orders;

    public ReleaseReturnRefundAction(ShipmentDao shipments, RefundDao refunds, OrderDao orders) {
        this.shipments = shipments;
        this.refunds = refunds;
        this.orders = orders;
    }

    @Override
    public Set<String> codes() {
        return Set.of("SCAN_RETURN_AND_RELEASE_REFUND");
    }

    @Override
    public List<String> execute(Ticket t, String actor) {
        shipments.firstFor(t.getOrderId()).ifPresent(s ->
                shipments.scan(s, ShipmentStatus.RETURN_RECEIVED, null, Instant.now(), null, actor));
        if (t.getRefundId() != null) refunds.updateStatus(refunds.get(t.getRefundId()), RefundStatus.APPROVED, null, actor);
        orders.updateStatus(orders.get(t.getOrderId()), OrderStatus.RETURNED, actor);
        return List.of("Return scanned, refund released, order marked RETURNED (trust hook fired)");
    }

    @Override
    public String customerReply(BigDecimal amount) {
        return RELEASED.formatted(TicketAction.amount(amount));
    }
}
