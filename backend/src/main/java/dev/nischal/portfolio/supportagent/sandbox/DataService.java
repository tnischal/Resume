package dev.nischal.portfolio.supportagent.sandbox;

import dev.nischal.portfolio.supportagent.domain.*;
import dev.nischal.portfolio.supportagent.domain.Enums.*;
import dev.nischal.portfolio.supportagent.trace.AuditService;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import dev.nischal.portfolio.supportagent.trust.TrustService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Every write to order/payment/shipment/refund data goes through here, so each change is
 * tracked for the DB diff, audited, and fires the Trust Score hooks.
 */
@Service
public class DataService {

    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final ShipmentRepository shipments;
    private final RefundRepository refunds;
    private final TrustService trust;
    private final ChangeTracker tracker;
    private final AuditService audit;

    public DataService(CustomerRepository customers, OrderRepository orders, PaymentRepository payments,
                       ShipmentRepository shipments, RefundRepository refunds, TrustService trust,
                       ChangeTracker tracker, AuditService audit) {
        this.customers = customers;
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
        this.trust = trust;
        this.tracker = tracker;
        this.audit = audit;
    }

    public Customer createCustomer(String name, String email, int accountAgeDays, String persona, String hint) {
        Customer c = new Customer();
        c.setName(name);
        c.setEmail(email);
        c.setPersona(persona);
        c.setPersonaHint(hint);
        c.setCreatedAt(Instant.now().minus(Duration.ofDays(accountAgeDays)));
        c.setTrustScore(TrustService.START);
        customers.save(c);
        tracker.inserted("customers", c.getId(), c);
        trust.record(c.getId(), TrustService.START, "New customer starting score", TrustService.START, "system", c.getCreatedAt());
        return c;
    }

    public CustomerOrder createOrder(Long customerId, String item, BigDecimal amount, OrderStatus orderStatus,
                                     PaymentStatus paymentStatus, ShipmentStatus shipmentStatus,
                                     ProofOfDelivery proof, int daysAgo, String actor) {
        customer(customerId);
        CustomerOrder o = new CustomerOrder();
        o.setId(orders.maxId() + 1);
        o.setCustomerId(customerId);
        o.setItem(item);
        o.setAmount(amount);
        o.setStatus(orderStatus);
        o.setCreatedAt(Instant.now().minus(Duration.ofDays(daysAgo)));
        orders.save(o);
        tracker.inserted("orders", o.getId(), o);

        if (paymentStatus != null) addPayment(o.getId(), amount, paymentStatus, o.getCreatedAt());
        if (shipmentStatus != null) {
            Shipment s = new Shipment();
            s.setOrderId(o.getId());
            s.setCarrier("UPS");
            s.setTrackingNo("1Z" + (100000 + o.getId() * 7));
            s.setStatus(shipmentStatus);
            s.setProofOfDelivery(proof == null ? ProofOfDelivery.NONE : proof);
            s.setLastScanAt(Instant.now().minus(Duration.ofDays(Math.max(0, daysAgo - 3))));
            s.setLastScanLocation(shipmentStatus == ShipmentStatus.DELIVERED ? "Customer address" : "Dallas, TX hub");
            shipments.save(s);
            tracker.inserted("shipments", s.getId(), s);
        }
        audit.log(null, actor, "ORDER_CREATED", "order #" + o.getId() + " " + item + " $" + amount);
        return o;
    }

    public Payment addPayment(Long orderId, BigDecimal amount, PaymentStatus status, Instant at) {
        Payment p = new Payment();
        p.setOrderId(orderId);
        p.setAmount(amount);
        p.setStatus(status);
        p.setMethod("VISA ****4242");
        p.setCreatedAt(at == null ? Instant.now() : at);
        payments.save(p);
        tracker.inserted("payments", p.getId(), p);
        return p;
    }

    public Shipment addShipment(Long orderId, ShipmentStatus status, ProofOfDelivery proof, String carrier, String actor) {
        order(orderId);
        Shipment s = new Shipment();
        s.setOrderId(orderId);
        s.setCarrier(carrier == null || carrier.isBlank() ? "UPS" : carrier);
        s.setTrackingNo("1Z" + (100000 + orderId * 7));
        s.setStatus(status);
        s.setProofOfDelivery(proof == null ? ProofOfDelivery.NONE : proof);
        s.setLastScanAt(Instant.now());
        s.setLastScanLocation(status == ShipmentStatus.DELIVERED ? "Customer address" : "Dallas, TX hub");
        shipments.save(s);
        tracker.inserted("shipments", s.getId(), s);
        audit.log(null, actor, "SHIPMENT_CREATED", "shipment for #" + orderId + " " + status);
        return s;
    }

    public CustomerOrder updateOrderStatus(Long orderId, OrderStatus status, String actor) {
        CustomerOrder o = order(orderId);
        OrderStatus old = o.getStatus();
        if (old == status) return o;
        Map<String, Object> before = tracker.snapshot(o);
        o.setStatus(status);
        orders.save(o);
        tracker.updated("orders", o.getId(), before, o);
        audit.log(null, actor, "ORDER_STATUS", "order #" + orderId + " " + old + " -> " + status);

        // Trust Score hooks
        Customer c = customer(o.getCustomerId());
        if (status == OrderStatus.RETURNED) {
            boolean legit = refunds.findByOrderIdOrderByIdAsc(orderId).stream()
                    .anyMatch(r -> r.getReason() != null && r.getReason().toLowerCase().contains("carrier-confirmed"));
            trust.apply(c, legit ? TrustService.LEGIT_RETURN : TrustService.RETURN,
                    (legit ? "Legit return" : "Return") + " on order #" + orderId, actor);
        } else if (status == OrderStatus.DELIVERED) {
            trust.apply(c, TrustService.ORDER_KEPT, "Order #" + orderId + " delivered and kept", actor);
        }
        return o;
    }

    public Payment updatePayment(Long paymentId, PaymentStatus status, String actor) {
        Payment p = payments.findById(paymentId).orElseThrow(() -> new NoSuchElementException("payment " + paymentId));
        Map<String, Object> before = tracker.snapshot(p);
        p.setStatus(status);
        payments.save(p);
        tracker.updated("payments", p.getId(), before, p);
        audit.log(null, actor, "PAYMENT_STATUS", "payment " + paymentId + " -> " + status);
        return p;
    }

    public Shipment updateShipment(Long shipmentId, ShipmentStatus status, ProofOfDelivery proof, Integer lastScanDaysAgo, String actor) {
        Shipment s = shipments.findById(shipmentId).orElseThrow(() -> new NoSuchElementException("shipment " + shipmentId));
        Map<String, Object> before = tracker.snapshot(s);
        if (status != null) s.setStatus(status);
        if (proof != null) s.setProofOfDelivery(proof);
        if (lastScanDaysAgo != null) s.setLastScanAt(Instant.now().minus(Duration.ofDays(lastScanDaysAgo)));
        shipments.save(s);
        tracker.updated("shipments", s.getId(), before, s);
        audit.log(null, actor, "SHIPMENT_STATUS", "shipment " + shipmentId + " -> " + s.getStatus());
        return s;
    }

    /** A carrier scan: new status, optional proof, and where the parcel was scanned. */
    public Shipment scanShipment(Long shipmentId, ShipmentStatus status, ProofOfDelivery proof, String location, String actor) {
        Shipment s = shipments.findById(shipmentId).orElseThrow(() -> new NoSuchElementException("shipment " + shipmentId));
        Map<String, Object> before = tracker.snapshot(s);
        s.setStatus(status);
        if (proof != null) s.setProofOfDelivery(proof);
        s.setLastScanAt(Instant.now());
        if (location != null) s.setLastScanLocation(location);
        shipments.save(s);
        tracker.updated("shipments", s.getId(), before, s);
        audit.log(null, actor, "SHIPMENT_SCAN", "shipment " + shipmentId + " -> " + status + (location == null ? "" : " @ " + location));
        return s;
    }

    public Refund createRefund(Long orderId, BigDecimal amount, RefundStatus status, String reason, String errorCode, String actor) {
        order(orderId);
        Refund r = new Refund();
        r.setOrderId(orderId);
        r.setAmount(amount);
        r.setStatus(status);
        r.setReason(reason);
        r.setErrorCode(errorCode);
        r.setCreatedAt(Instant.now());
        r.setUpdatedAt(Instant.now());
        refunds.save(r);
        tracker.inserted("refunds", r.getId(), r);
        audit.log(null, actor, "REFUND_CREATED", "refund on #" + orderId + " $" + amount + " " + status);
        return r;
    }

    public Refund updateRefund(Long refundId, RefundStatus status, String errorCode, String actor) {
        Refund r = refunds.findById(refundId).orElseThrow(() -> new NoSuchElementException("refund " + refundId));
        Map<String, Object> before = tracker.snapshot(r);
        if (status != null) r.setStatus(status);
        r.setErrorCode(errorCode == null || errorCode.isBlank() ? null : errorCode);
        r.setUpdatedAt(Instant.now());
        refunds.save(r);
        tracker.updated("refunds", r.getId(), before, r);
        audit.log(null, actor, "REFUND_STATUS", "refund " + refundId + " -> " + r.getStatus());
        return r;
    }

    /** Approves money back: creates an APPROVED refund and moves the payment to (partially) refunded. */
    public Refund approveRefund(Long orderId, BigDecimal amount, String reason, String actor) {
        Refund r = createRefund(orderId, amount, RefundStatus.APPROVED, reason, null, actor);
        List<Payment> ps = payments.findByOrderIdOrderByIdAsc(orderId);
        ps.stream().filter(p -> p.getStatus() == PaymentStatus.CAPTURED || p.getStatus() == PaymentStatus.PARTIALLY_REFUNDED)
                .findFirst().ifPresent(p -> {
                    BigDecimal refunded = refundedTotal(orderId);
                    updatePayment(p.getId(), refunded.compareTo(p.getAmount()) >= 0 ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED, actor);
                });
        return r;
    }

    public BigDecimal refundedTotal(Long orderId) {
        return refunds.findByOrderIdOrderByIdAsc(orderId).stream()
                .filter(r -> r.getStatus() == RefundStatus.APPROVED || r.getStatus() == RefundStatus.PROCESSING || r.getStatus() == RefundStatus.COMPLETED)
                .map(Refund::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Customer customer(Long id) {
        return customers.findById(id).orElseThrow(() -> new NoSuchElementException("customer " + id));
    }

    public CustomerOrder order(Long id) {
        return orders.findById(id).orElseThrow(() -> new NoSuchElementException("order " + id));
    }
}
