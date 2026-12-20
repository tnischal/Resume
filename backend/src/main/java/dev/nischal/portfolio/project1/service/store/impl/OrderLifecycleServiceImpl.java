package dev.nischal.portfolio.project1.service.store.impl;

import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.PaymentDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.service.store.OrderLifecycleService;
import dev.nischal.portfolio.project1.service.trust.TrustRules;
import dev.nischal.portfolio.project1.service.trust.TrustService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Service
public class OrderLifecycleServiceImpl implements OrderLifecycleService {

    private final CustomerDao customers;
    private final OrderDao orders;
    private final PaymentDao payments;
    private final ShipmentDao shipments;
    private final RefundDao refunds;
    private final TrustService trust;

    public OrderLifecycleServiceImpl(CustomerDao customers, OrderDao orders, PaymentDao payments,
                                     ShipmentDao shipments, RefundDao refunds, TrustService trust) {
        this.customers = customers;
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
        this.trust = trust;
    }

    @Override
    public Customer registerCustomer(String name, String email, int accountAgeDays, String persona, String hint, boolean vip) {
        Customer c = customers.create(name, email, accountAgeDays, persona, hint, vip, TrustRules.START);
        trust.record(c.getId(), TrustRules.START, "New customer starting score", TrustRules.START, "system", c.getCreatedAt());
        return c;
    }

    @Override
    public CustomerOrder placeOrder(Long orderId, Long customerId, String item, BigDecimal amount, OrderStatus orderStatus,
                                    PaymentStatus paymentStatus, ShipmentStatus shipmentStatus, ProofOfDelivery proof,
                                    int daysAgo, String actor) {
        customers.get(customerId);
        CustomerOrder o = orders.create(orderId, customerId, item, amount, orderStatus, daysAgo, actor);
        if (paymentStatus != null) payments.create(o.getId(), amount, paymentStatus, o.getCreatedAt());
        if (shipmentStatus != null) {
            Instant lastScan = Instant.now().minus(Duration.ofDays(Math.max(0, daysAgo - 3)));
            shipments.create(o.getId(), shipmentStatus, proof, null, lastScan, null, actor);
        }
        return o;
    }

    @Override
    public Refund approveRefund(Long orderId, BigDecimal amount, String reason, String actor) {
        orders.get(orderId);
        Refund r = refunds.create(orderId, amount, RefundStatus.APPROVED, reason, null, null, actor);
        payments.settledFor(orderId).ifPresent(p -> {
            boolean full = refunds.refundedTotal(orderId).compareTo(p.getAmount()) >= 0;
            payments.updateStatus(p, full ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED, actor);
        });
        return r;
    }

    @Override
    public void markPaymentRefunded(Long orderId, String actor) {
        payments.byOrder(orderId).stream().filter(p -> p.getStatus() == PaymentStatus.CAPTURED).findFirst()
                .ifPresent(p -> payments.updateStatus(p, PaymentStatus.REFUNDED, actor));
    }
}
