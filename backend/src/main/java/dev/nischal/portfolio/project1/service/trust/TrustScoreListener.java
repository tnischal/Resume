package dev.nischal.portfolio.project1.service.trust;

import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dto.event.OrderStatusChanged;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Trust Score hooks on the order lifecycle: delivered-and-kept raises trust, returns lower it.
 * Listens to order events instead of being called by the order code (open/closed: new hooks
 * are new listeners, the order DAO never changes).
 */
@Component
public class TrustScoreListener {

    static final String CARRIER_CONFIRMED = "carrier-confirmed";

    private final TrustService trust;
    private final CustomerDao customers;
    private final RefundDao refunds;

    public TrustScoreListener(TrustService trust, CustomerDao customers, RefundDao refunds) {
        this.trust = trust;
        this.customers = customers;
        this.refunds = refunds;
    }

    @EventListener
    public void on(OrderStatusChanged e) {
        Long orderId = e.order().getId();
        if (e.to() == OrderStatus.DELIVERED) {
            trust.apply(owner(e), TrustRules.ORDER_KEPT, "Order #" + orderId + " delivered and kept", e.actor());
        } else if (e.to() == OrderStatus.RETURNED) {
            boolean legit = refunds.byOrder(orderId).stream()
                    .anyMatch(r -> r.getReason() != null && r.getReason().toLowerCase().contains(CARRIER_CONFIRMED));
            trust.apply(owner(e), legit ? TrustRules.LEGIT_RETURN : TrustRules.RETURN,
                    (legit ? "Legit return" : "Return") + " on order #" + orderId, e.actor());
        }
    }

    private Customer owner(OrderStatusChanged e) {
        return customers.get(e.order().getCustomerId());
    }
}
