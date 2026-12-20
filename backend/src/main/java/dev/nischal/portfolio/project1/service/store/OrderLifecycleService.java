package dev.nischal.portfolio.project1.service.store;

import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;

import java.math.BigDecimal;

/**
 * Multi-table store operations that must stay consistent (an order with its payment and shipment,
 * a refund with its payment). Used by the data admin, the AI agent, Help Desk actions and live traffic.
 */
public interface OrderLifecycleService {

    /** New customer with the default starting Trust Score, recorded as a trust event. */
    Customer registerCustomer(String name, String email, int accountAgeDays, String persona, String hint, boolean vip);

    /** Order plus optional payment and shipment rows. {@code orderId} null = next free number. */
    CustomerOrder placeOrder(Long orderId, Long customerId, String item, BigDecimal amount, OrderStatus orderStatus,
                             PaymentStatus paymentStatus, ShipmentStatus shipmentStatus, ProofOfDelivery proof,
                             int daysAgo, String actor);

    /** Creates an APPROVED refund and moves the payment to PARTIALLY_REFUNDED or REFUNDED. */
    Refund approveRefund(Long orderId, BigDecimal amount, String reason, String actor);

    /** Marks the settled payment of an order as fully refunded (return received). */
    void markPaymentRefunded(Long orderId, String actor);
}
