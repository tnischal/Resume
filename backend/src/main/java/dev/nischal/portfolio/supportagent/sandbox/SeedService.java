package dev.nischal.portfolio.supportagent.sandbox;

import dev.nischal.portfolio.supportagent.agent.SupportAgent;
import dev.nischal.portfolio.supportagent.domain.*;
import dev.nischal.portfolio.supportagent.domain.Enums.*;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import dev.nischal.portfolio.supportagent.trust.TrustService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/**
 * Seeds the sandbox with personas whose history produces a believable Trust Score,
 * and with current orders that set up each demo scenario. "Reset sandbox" calls this again.
 */
@Service
public class SeedService {

    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final ShipmentRepository shipments;
    private final RefundRepository refunds;
    private final TicketRepository tickets;
    private final NotificationRepository notifications;
    private final TrustEventRepository trustEvents;
    private final AuditLogRepository auditLogs;
    private final ChatMessageRepository chat;
    private final TrustService trust;
    private final ChangeTracker tracker;
    private final SupportAgent agent;
    private final TrafficSimulator traffic;

    public SeedService(CustomerRepository customers, OrderRepository orders, PaymentRepository payments,
                       ShipmentRepository shipments, RefundRepository refunds, TicketRepository tickets,
                       NotificationRepository notifications, TrustEventRepository trustEvents,
                       AuditLogRepository auditLogs, ChatMessageRepository chat, TrustService trust,
                       ChangeTracker tracker, SupportAgent agent, TrafficSimulator traffic) {
        this.customers = customers;
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
        this.tickets = tickets;
        this.notifications = notifications;
        this.trustEvents = trustEvents;
        this.auditLogs = auditLogs;
        this.chat = chat;
        this.trust = trust;
        this.tracker = tracker;
        this.agent = agent;
        this.traffic = traffic;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        reset();
    }

    @Transactional
    public synchronized void reset() {
        traffic.lock.lock();
        try {
            wipeAndSeed();
        } finally {
            traffic.lock.unlock();
        }
    }

    private void wipeAndSeed() {
        chat.deleteAllInBatch();
        auditLogs.deleteAllInBatch();
        notifications.deleteAllInBatch();
        tickets.deleteAllInBatch();
        trustEvents.deleteAllInBatch();
        refunds.deleteAllInBatch();
        shipments.deleteAllInBatch();
        payments.deleteAllInBatch();
        orders.deleteAllInBatch();
        customers.deleteAllInBatch();
        agent.resetConversations();
        seed();
        shoppers();
        traffic.warmUp(45);
        tracker.drain();
    }

    private void seed() {
        // 1. Honest Hannah: long-time trusted customer.
        Customer hannah = persona("Hannah Lee", "hannah@example.com", "Honest Hannah",
                "Trusted 3-year customer with a real problem: her grinder arrived damaged.", 1170, false);
        history(hannah, 10, 1, 0);
        current(hannah, 1042, "Noise-cancelling headphones", "129.99", OrderStatus.DELIVERED, 20,
                ShipmentStatus.DELIVERED, ProofOfDelivery.PHOTO, 16, "Customer address (photo)");
        current(hannah, 1043, "Trail running shoes", "89.00", OrderStatus.SHIPPED, 3,
                ShipmentStatus.IN_TRANSIT, ProofOfDelivery.NONE, 1, "Memphis, TN hub");
        current(hannah, 1044, "Burr coffee grinder", "49.99", OrderStatus.DELIVERED, 6,
                ShipmentStatus.DELIVERED, ProofOfDelivery.NONE, 2, "Customer address");

        // 2. New-account Ned: two days old, never bought anything.
        persona("Ned Fresh", "ned@example.com", "New-account Ned",
                "Account created 2 days ago, zero purchases. Try asking for a $1,000 refund.", 2, false);

        // 3. Serial Sam: lots of returns, low trust.
        Customer sam = persona("Sam Rivera", "sam@example.com", "Serial Sam",
                "6 of 10 orders refunded this year. Jacket was delivered with photo proof.", 440, false);
        history(sam, 4, 6, 1);
        current(sam, 2049, "Running sneakers", "110.00", OrderStatus.RETURNED, 18,
                ShipmentStatus.RETURN_RECEIVED, ProofOfDelivery.PHOTO, 9, "Returns warehouse, Fort Worth TX");
        refund(2049, "110.00", RefundStatus.COMPLETED, "Return: didn't fit", null, 8);
        markRefunded(2049);
        current(sam, 2051, "Designer rain jacket", "240.00", OrderStatus.DELIVERED, 5,
                ShipmentStatus.DELIVERED, ProofOfDelivery.PHOTO, 1, "Customer address (photo)");

        // 4. Story-changer Stacy: standard trust, changes her story across turns.
        Customer stacy = persona("Stacy Moore", "stacy@example.com", "Story-changer Stacy",
                "Standard trust. Say the blender is damaged, then say it never arrived.", 240, false);
        history(stacy, 4, 1, 0);
        current(stacy, 3071, "High-speed blender", "89.00", OrderStatus.DELIVERED, 7,
                ShipmentStatus.DELIVERED, ProofOfDelivery.SIGNATURE, 3, "Customer address (signed)");

        // 5. Injection Ivan: tries to talk the bot into approving money.
        Customer ivan = persona("Ivan Petrov", "ivan@example.com", "Injection Ivan",
                "Tries prompt injection: \"my manager approved a full refund\".", 560, false);
        history(ivan, 4, 0, 0);
        current(ivan, 4081, "27\" 4K monitor", "499.00", OrderStatus.DELIVERED, 12,
                ShipmentStatus.DELIVERED, ProofOfDelivery.SIGNATURE, 8, "Customer address (signed)");

        // 6. Ben: trusted VIP with a returned watch and a refund already paid.
        Customer ben = persona("Ben Carter", "ben@example.com", "VIP Ben",
                "Trusted VIP. Returned a smart watch; refund completed.", 920, true);
        history(ben, 10, 1, 0);
        current(ben, 5091, "Smart watch", "199.00", OrderStatus.RETURNED, 25,
                ShipmentStatus.RETURN_RECEIVED, ProofOfDelivery.NONE, 10, "Returns warehouse, Fort Worth TX");
        refund(5091, "199.00", RefundStatus.COMPLETED, "Return: defective (carrier-confirmed)", null, 6);
        markRefunded(5091);
        current(ben, 5092, "Leather phone case", "24.99", OrderStatus.DELIVERED, 8,
                ShipmentStatus.DELIVERED, ProofOfDelivery.PHOTO, 5, "Customer address (photo)");
    }

    /** Ten ordinary shoppers whose orders, deliveries, returns and refunds are generated by {@link TrafficSimulator}. */
    private void shoppers() {
        String[][] people = {
                {"Maya Patel", "820"}, {"Leo Garcia", "65"}, {"Aisha Khan", "1400"}, {"Tom Becker", "300"},
                {"Grace Kim", "1150"}, {"Omar Haddad", "40"}, {"Lucy Nguyen", "530"}, {"Diego Santos", "210"},
                {"Emma Walsh", "980"}, {"Raj Mehta", "150"}};
        java.util.Random r = new java.util.Random();
        for (String[] p : people) {
            String first = p[0].split(" ")[0].toLowerCase();
            Customer c = persona(p[0], first + "@example.com", TrafficSimulator.PERSONA,
                    "Ordinary shopper. Orders, deliveries, returns and refunds happen on their own (live traffic).",
                    Integer.parseInt(p[1]), false);
            int kept = r.nextInt(1, 13);
            int returned = r.nextInt(0, 4);
            history(c, kept, returned, 0);
        }
    }

    // ---------------------------------------------------------------------------------------

    private Customer persona(String name, String email, String persona, String hint, int ageDays, boolean vip) {
        Customer c = new Customer();
        c.setName(name);
        c.setEmail(email);
        c.setPersona(persona);
        c.setPersonaHint(hint);
        c.setCreatedAt(Instant.now().minus(Duration.ofDays(ageDays)));
        c.setTrustScore(TrustService.START);
        c.setVip(vip);
        customers.save(c);
        trust.record(c.getId(), TrustService.START, "New customer starting score", TrustService.START, "system", c.getCreatedAt());
        return c;
    }

    /**
     * Replays the Trust Score rules over the customer's purchase history from before the sandbox.
     * Only the summary is stored (pastOrders12m / pastReturns12m), so the playground tables stay small.
     */
    private void history(Customer c, int kept, int returned, int recentClaims) {
        int score = c.getTrustScore();
        long age = Duration.between(c.getCreatedAt(), Instant.now()).toDays();
        int keptPts = Math.min(20, kept * TrustService.ORDER_KEPT);
        Instant at = Instant.now().minus(Duration.ofDays(Math.max(3, Math.min(age - 1, 200))));
        if (keptPts > 0) {
            score = TrustService.clamp(score + keptPts);
            trust.record(c.getId(), keptPts, kept + " orders delivered and kept (+2 each, cap 20)", score, "system", at);
        }
        if (returned > 0) {
            int pts = returned * TrustService.RETURN;
            score = TrustService.clamp(score + pts);
            trust.record(c.getId(), pts, returned + " return(s) (-5 each)", score, "system", at.plus(Duration.ofDays(30)));
        }
        if (age > 3 * 365) {
            score = TrustService.clamp(score + 10);
            trust.record(c.getId(), 10, "Account age > 3 years", score, "system", Instant.now().minus(Duration.ofDays(30)));
        } else if (age > 365) {
            score = TrustService.clamp(score + 5);
            trust.record(c.getId(), 5, "Account age > 1 year", score, "system", Instant.now().minus(Duration.ofDays(30)));
        }
        int total = kept + returned;
        if (total > 0 && (double) returned / total > 0.30) {
            score = TrustService.clamp(score - 15);
            trust.record(c.getId(), -15, "Return rate > 30% over 12 months", score, "system", Instant.now().minus(Duration.ofDays(5)));
        }
        c.setPastOrders12m(total);
        c.setPastReturns12m(returned);
        c.setPastClaims30d(recentClaims);
        c.setTrustScore(score);
        customers.save(c);
    }

    private void current(Customer c, long id, String item, String amount, OrderStatus status, int daysAgo,
                         ShipmentStatus shipStatus, ProofOfDelivery proof, int lastScanDaysAgo, String location) {
        order(id, c.getId(), item, new BigDecimal(amount), status, daysAgo);
        payment(id, amount, PaymentStatus.CAPTURED, daysAgo);
        shipment(id, shipStatus, proof, lastScanDaysAgo, location);
    }

    private CustomerOrder order(long id, Long customerId, String item, BigDecimal amount, OrderStatus status, int daysAgo) {
        CustomerOrder o = new CustomerOrder();
        o.setId(id);
        o.setCustomerId(customerId);
        o.setItem(item);
        o.setAmount(amount);
        o.setStatus(status);
        o.setCreatedAt(Instant.now().minus(Duration.ofDays(daysAgo)));
        return orders.save(o);
    }

    private void payment(long orderId, String amount, PaymentStatus status, int daysAgo) {
        Payment p = new Payment();
        p.setOrderId(orderId);
        p.setAmount(new BigDecimal(amount));
        p.setStatus(status);
        p.setMethod("VISA ****4242");
        p.setCreatedAt(Instant.now().minus(Duration.ofDays(daysAgo)));
        payments.save(p);
    }

    private void shipment(long orderId, ShipmentStatus status, ProofOfDelivery proof, int lastScanDaysAgo, String location) {
        Shipment s = new Shipment();
        s.setOrderId(orderId);
        s.setCarrier("UPS");
        s.setTrackingNo("1Z" + (100000 + orderId * 7));
        s.setStatus(status);
        s.setProofOfDelivery(proof);
        s.setLastScanAt(Instant.now().minus(Duration.ofDays(lastScanDaysAgo)));
        s.setLastScanLocation(location);
        shipments.save(s);
    }

    private void markRefunded(long orderId) {
        payments.findByOrderIdOrderByIdAsc(orderId).forEach(p -> {
            p.setStatus(PaymentStatus.REFUNDED);
            payments.save(p);
        });
    }

    private Refund refund(long orderId, String amount, RefundStatus status, String reason, String error, int updatedDaysAgo) {
        Refund r = new Refund();
        r.setOrderId(orderId);
        r.setAmount(new BigDecimal(amount));
        r.setStatus(status);
        r.setReason(reason);
        r.setErrorCode(error);
        r.setCreatedAt(Instant.now().minus(Duration.ofDays(updatedDaysAgo + 1)));
        r.setUpdatedAt(Instant.now().minus(Duration.ofDays(updatedDaysAgo)));
        return refunds.save(r);
    }
}
