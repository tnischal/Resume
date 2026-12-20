package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Order and shipment services disagreed; the shipment (carrier) is the source of truth. */
@Component
public class ReconcileStatusAction implements TicketAction {

    private final OrderDao orders;
    private final ShipmentDao shipments;

    public ReconcileStatusAction(OrderDao orders, ShipmentDao shipments) {
        this.orders = orders;
        this.shipments = shipments;
    }

    @Override
    public Set<String> codes() {
        return Set.of("RECONCILE_STATUS");
    }

    @Override
    public List<String> execute(Ticket t, String actor) {
        return shipments.firstFor(t.getOrderId()).map(s -> {
            OrderStatus target = s.getStatus() == ShipmentStatus.DELIVERED ? OrderStatus.DELIVERED : OrderStatus.SHIPPED;
            orders.updateStatus(orders.get(t.getOrderId()), target, actor);
            return List.of("Order status reconciled to " + target);
        }).orElse(List.of("No shipment to reconcile against"));
    }

    @Override
    public String customerReply(BigDecimal amount) {
        return "Thanks for your patience. Our team has fixed the tracking status on your order.";
    }
}
