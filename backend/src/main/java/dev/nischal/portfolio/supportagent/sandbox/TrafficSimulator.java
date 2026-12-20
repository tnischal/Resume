package dev.nischal.portfolio.supportagent.sandbox;

import dev.nischal.portfolio.supportagent.domain.*;
import dev.nischal.portfolio.supportagent.domain.Enums.*;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Background store traffic. Every few seconds one random thing happens to one of the
 * "Live shopper" customers, the way it would in a real shop: a purchase, a payment,
 * a shipment scan, a delivery, a return, a refund. Each event names the Kafka topic it
 * would be published on and the services that would consume it.
 *
 * All writes go through {@link DataService}, so Trust Score hooks fire exactly as they do
 * for manual edits (delivered and kept +2, return -5). The simulator only runs while
 * somebody has the page open, and it stops creating orders past a cap so the tables stay readable.
 */
@Component
public class TrafficSimulator {

    public static final String PERSONA = "Live shopper";
    static final String ACTOR = "traffic-sim";

    public record TrafficEvent(long id, Instant at, String customer, Long customerId, Long orderId,
                               String type, String topic, String producer, List<String> consumers, String text) { }

    record Product(String name, String price) { }

    private static final List<Product> CATALOG = List.of(
            new Product("Wireless earbuds", "59.99"), new Product("Yoga mat", "29.50"),
            new Product("Mechanical keyboard", "119.00"), new Product("Air fryer", "89.99"),
            new Product("Hiking backpack", "74.00"), new Product("Desk lamp", "34.99"),
            new Product("Cast iron skillet", "42.00"), new Product("Bluetooth speaker", "65.00"),
            new Product("Running jacket", "98.00"), new Product("Smart plug (2-pack)", "24.99"),
            new Product("Office chair", "219.00"), new Product("Water bottle", "18.00"),
            new Product("Gaming mouse", "49.99"), new Product("Kids' sneakers", "39.99"),
            new Product("Robot vacuum", "249.00"), new Product("Electric kettle", "36.00"));

    private static final List<String> HUBS = List.of("Dallas, TX hub", "Memphis, TN hub", "Louisville, KY hub",
            "Ontario, CA hub", "Chicago, IL hub", "Atlanta, GA hub");
    private static final List<String> CARRIERS = List.of("UPS", "FedEx", "USPS");
    private static final List<String> RETURN_REASONS = List.of("Didn't fit", "Changed my mind", "Not as described",
            "Arrived late", "Defective (carrier-confirmed)", "Ordered by mistake");

    /** Shared with SeedService so a sandbox reset never runs in the middle of a tick. */
    final ReentrantLock lock = new ReentrantLock();

    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final ShipmentRepository shipments;
    private final RefundRepository refunds;
    private final DataService data;
    private final ChangeTracker tracker;
    private final int maxOrders;
    private final long idlePauseMs;

    private final Deque<TrafficEvent> feed = new ArrayDeque<>();
    private long nextEventId = 1;
    private volatile boolean running = true;
    private volatile long lastViewedAt = 0;
    private final Map<String, Integer> counts = new LinkedHashMap<>();

    public TrafficSimulator(CustomerRepository customers, OrderRepository orders, PaymentRepository payments,
                            ShipmentRepository shipments, RefundRepository refunds, DataService data,
                            ChangeTracker tracker,
                            @Value("${app.traffic.max-orders:90}") int maxOrders,
                            @Value("${app.traffic.idle-pause-ms:120000}") long idlePauseMs) {
        this.customers = customers;
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
        this.data = data;
        this.tracker = tracker;
        this.maxOrders = maxOrders;
        this.idlePauseMs = idlePauseMs;
    }

    // ---------------------------------------------------------------- control

    @Scheduled(initialDelayString = "${app.traffic.interval-ms:3500}", fixedDelayString = "${app.traffic.interval-ms:3500}")
    public void scheduledTick() {
        if (!running || System.currentTimeMillis() - lastViewedAt > idlePauseMs) return;
        if (!lock.tryLock()) return;
        try {
            tick();
        } catch (RuntimeException e) {
            // A row a visitor just edited may have moved under us; skip this tick.
        } finally {
            tracker.drain();
            lock.unlock();
        }
    }

    /** Runs a few ticks right after seeding so the shop already has history. Caller holds the lock. */
    void warmUp(int ticks) {
        synchronized (feed) {
            feed.clear();
            counts.clear();
        }
        for (int i = 0; i < ticks; i++) {
            try { tick(); } catch (RuntimeException ignored) { }
        }
        tracker.drain();
    }

    public void setRunning(boolean on) { this.running = on; }

    public Map<String, Object> view(long afterId) {
        lastViewedAt = System.currentTimeMillis();
        List<TrafficEvent> events;
        Map<String, Integer> c;
        synchronized (feed) {
            events = feed.stream().filter(e -> e.id() > afterId).toList();
            c = new LinkedHashMap<>(counts);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("running", running);
        m.put("lastId", nextEventId - 1);
        m.put("events", events);
        m.put("counts", c);
        return m;
    }

    // ---------------------------------------------------------------- one random event

    void tick() {
        tracker.start();
        List<Customer> shoppers = customers.findAll().stream().filter(c -> PERSONA.equals(c.getPersona())).toList();
        if (shoppers.isEmpty()) return;
        Set<Long> ids = new HashSet<>();
        shoppers.forEach(c -> ids.add(c.getId()));
        List<CustomerOrder> mine = orders.findAll().stream().filter(o -> ids.contains(o.getCustomerId())).toList();

        // Candidate events with weights; only those that have something to act on are offered.
        Map<String, Supplier<Boolean>> actions = new LinkedHashMap<>();
        Map<String, Integer> weights = new LinkedHashMap<>();
        List<CustomerOrder> paid = by(mine, OrderStatus.PAID);
        List<Shipment> labels = shipmentsOf(mine, ShipmentStatus.LABEL_CREATED);
        List<Shipment> transit = shipmentsOf(mine, ShipmentStatus.IN_TRANSIT);
        List<CustomerOrder> delivered = by(mine, OrderStatus.DELIVERED).stream()
                .filter(o -> refunds.findByOrderIdOrderByIdAsc(o.getId()).isEmpty()).toList();
        List<Shipment> returning = shipmentsOf(mine, ShipmentStatus.RETURN_IN_TRANSIT);
        List<Refund> approved = refundsOf(mine, RefundStatus.APPROVED);
        List<Refund> processing = refundsOf(mine, RefundStatus.PROCESSING);

        if (mine.size() < maxOrders) offer(actions, weights, "purchase", 6, () -> purchase(pick(shoppers)));
        if (!paid.isEmpty()) offer(actions, weights, "ship", 4, () -> ship(pick(paid)));
        if (!labels.isEmpty()) offer(actions, weights, "transit", 4, () -> transit(pick(labels)));
        if (!transit.isEmpty()) offer(actions, weights, "deliver", 5, () -> deliver(pick(transit)));
        if (!delivered.isEmpty()) offer(actions, weights, "return", 2, () -> requestReturn(pick(delivered)));
        if (!delivered.isEmpty()) offer(actions, weights, "partial", 1, () -> partialCredit(pick(delivered)));
        if (!returning.isEmpty()) offer(actions, weights, "received", 3, () -> returnReceived(pick(returning)));
        if (!approved.isEmpty()) offer(actions, weights, "processing", 3, () -> refundProcessing(pick(approved)));
        if (!processing.isEmpty()) offer(actions, weights, "completed", 3, () -> refundCompleted(pick(processing)));
        if (actions.isEmpty()) return;

        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        int r = rnd().nextInt(total);
        for (Map.Entry<String, Integer> w : weights.entrySet()) {
            r -= w.getValue();
            if (r < 0) {
                actions.get(w.getKey()).get();
                return;
            }
        }
    }

    // ---------------------------------------------------------------- event handlers

    private boolean purchase(Customer c) {
        Product p = pick(CATALOG);
        int qty = rnd().nextInt(10) < 8 ? 1 : 2;
        BigDecimal amount = new BigDecimal(p.price()).multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
        String item = qty == 1 ? p.name() : p.name() + " x2";
        CustomerOrder o = data.createOrder(c.getId(), item, amount, OrderStatus.PLACED, null, null, null, 0, ACTOR);
        emit(c, o.getId(), "ORDER_PLACED", "orders.created", "order-service", List.of("payment-service", "inventory-service"),
                first(c) + " ordered " + item + " for $" + amount);
        if (rnd().nextInt(100) < 7) {
            data.addPayment(o.getId(), amount, PaymentStatus.FAILED, Instant.now());
            data.updateOrderStatus(o.getId(), OrderStatus.CANCELLED, ACTOR);
            emit(c, o.getId(), "PAYMENT_FAILED", "payments.failed", "payment-service", List.of("order-service", "notification-service"),
                    "Card declined on #" + o.getId() + "; order cancelled");
        } else {
            data.addPayment(o.getId(), amount, PaymentStatus.CAPTURED, Instant.now());
            data.updateOrderStatus(o.getId(), OrderStatus.PAID, ACTOR);
            emit(c, o.getId(), "PAYMENT_CAPTURED", "payments.captured", "payment-service", List.of("order-service", "shipping-service"),
                    "$" + amount + " captured for #" + o.getId());
        }
        return true;
    }

    private boolean ship(CustomerOrder o) {
        data.addShipment(o.getId(), ShipmentStatus.LABEL_CREATED, ProofOfDelivery.NONE, pick(CARRIERS), ACTOR);
        data.updateOrderStatus(o.getId(), OrderStatus.SHIPPED, ACTOR);
        emit(owner(o), o.getId(), "SHIPMENT_CREATED", "shipments.created", "shipping-service", List.of("order-service", "notification-service"),
                "Label created for #" + o.getId() + " (" + o.getItem() + ")");
        return true;
    }

    private boolean transit(Shipment s) {
        String hub = pick(HUBS);
        data.scanShipment(s.getId(), ShipmentStatus.IN_TRANSIT, null, hub, ACTOR);
        emit(owner(s.getOrderId()), s.getOrderId(), "IN_TRANSIT", "shipments.updated", "shipping-service", List.of("order-service", "notification-service"),
                s.getCarrier() + " scanned #" + s.getOrderId() + " at " + hub);
        return true;
    }

    private boolean deliver(Shipment s) {
        if (rnd().nextInt(100) < 4) {
            data.scanShipment(s.getId(), ShipmentStatus.LOST, null, s.getLastScanLocation(), ACTOR);
            emit(owner(s.getOrderId()), s.getOrderId(), "SHIPMENT_LOST", "shipments.exception", "shipping-service", List.of("order-service", "support-agent"),
                    "Carrier lost #" + s.getOrderId() + " after " + s.getLastScanLocation());
            return true;
        }
        int p = rnd().nextInt(10);
        ProofOfDelivery proof = p < 6 ? ProofOfDelivery.PHOTO : p < 8 ? ProofOfDelivery.SIGNATURE : ProofOfDelivery.NONE;
        data.scanShipment(s.getId(), ShipmentStatus.DELIVERED, proof, "Customer address" + (proof == ProofOfDelivery.NONE ? "" : " (" + proof.name().toLowerCase() + ")"), ACTOR);
        data.updateOrderStatus(s.getOrderId(), OrderStatus.DELIVERED, ACTOR);
        emit(owner(s.getOrderId()), s.getOrderId(), "DELIVERED", "shipments.delivered", "shipping-service",
                List.of("order-service", "trust-service", "notification-service"),
                "#" + s.getOrderId() + " delivered (proof: " + proof + "); trust +2");
        return true;
    }

    private boolean requestReturn(CustomerOrder o) {
        String reason = pick(RETURN_REASONS);
        data.createRefund(o.getId(), o.getAmount(), RefundStatus.PENDING_WAREHOUSE, "Return: " + reason, null, ACTOR);
        data.updateOrderStatus(o.getId(), OrderStatus.RETURN_REQUESTED, ACTOR);
        shipments.findByOrderIdOrderByIdAsc(o.getId()).stream().findFirst().ifPresent(s ->
                data.scanShipment(s.getId(), ShipmentStatus.RETURN_IN_TRANSIT, null, "Return label scanned", ACTOR));
        emit(owner(o), o.getId(), "RETURN_REQUESTED", "returns.requested", "order-service", List.of("warehouse-service", "refund-service"),
                first(owner(o)) + " is returning " + o.getItem() + ": " + reason.toLowerCase());
        return true;
    }

    private boolean partialCredit(CustomerOrder o) {
        BigDecimal credit = o.getAmount().multiply(BigDecimal.valueOf(rnd().nextInt(15, 31))).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        data.approveRefund(o.getId(), credit, "Partial credit: minor damage (photo verified)", ACTOR);
        emit(owner(o), o.getId(), "PARTIAL_REFUND", "refunds.approved", "refund-service", List.of("payment-service", "notification-service"),
                "$" + credit + " partial credit on #" + o.getId() + " (minor damage, kept item)");
        return true;
    }

    private boolean returnReceived(Shipment s) {
        Long orderId = s.getOrderId();
        data.scanShipment(s.getId(), ShipmentStatus.RETURN_RECEIVED, null, "Returns warehouse, Fort Worth TX", ACTOR);
        Optional<Refund> pending = refunds.findByOrderIdOrderByIdAsc(orderId).stream()
                .filter(r -> r.getStatus() == RefundStatus.PENDING_WAREHOUSE).findFirst();
        pending.ifPresent(r -> {
            data.updateRefund(r.getId(), RefundStatus.APPROVED, null, ACTOR);
            payments.findByOrderIdOrderByIdAsc(orderId).stream()
                    .filter(p -> p.getStatus() == PaymentStatus.CAPTURED).findFirst()
                    .ifPresent(p -> data.updatePayment(p.getId(), PaymentStatus.REFUNDED, ACTOR));
        });
        data.updateOrderStatus(orderId, OrderStatus.RETURNED, ACTOR);
        emit(owner(orderId), orderId, "RETURN_RECEIVED", "returns.received", "warehouse-service",
                List.of("refund-service", "order-service", "trust-service"),
                "Warehouse received #" + orderId + "; refund approved; trust adjusted");
        return true;
    }

    private boolean refundProcessing(Refund r) {
        data.updateRefund(r.getId(), RefundStatus.PROCESSING, null, ACTOR);
        emit(owner(r.getOrderId()), r.getOrderId(), "REFUND_PROCESSING", "refunds.processing", "refund-service", List.of("payment-service"),
                "Refund $" + r.getAmount() + " sent to the card network for #" + r.getOrderId());
        return true;
    }

    private boolean refundCompleted(Refund r) {
        data.updateRefund(r.getId(), RefundStatus.COMPLETED, null, ACTOR);
        emit(owner(r.getOrderId()), r.getOrderId(), "REFUND_COMPLETED", "refunds.completed", "payment-service",
                List.of("order-service", "notification-service"),
                "$" + r.getAmount() + " back on the card for #" + r.getOrderId());
        return true;
    }

    // ---------------------------------------------------------------- helpers

    private void emit(Customer c, Long orderId, String type, String topic, String producer, List<String> consumers, String text) {
        synchronized (feed) {
            feed.addLast(new TrafficEvent(nextEventId++, Instant.now(), c == null ? "?" : c.getName(), c == null ? null : c.getId(),
                    orderId, type, topic, producer, consumers, text));
            while (feed.size() > 80) feed.removeFirst();
            counts.merge(type, 1, Integer::sum);
        }
    }

    private static void offer(Map<String, Supplier<Boolean>> actions, Map<String, Integer> weights,
                              String key, int weight, Supplier<Boolean> action) {
        actions.put(key, action);
        weights.put(key, weight);
    }

    private static List<CustomerOrder> by(List<CustomerOrder> list, OrderStatus status) {
        return list.stream().filter(o -> o.getStatus() == status).toList();
    }

    private List<Shipment> shipmentsOf(List<CustomerOrder> list, ShipmentStatus status) {
        List<Shipment> out = new ArrayList<>();
        for (CustomerOrder o : list) {
            shipments.findByOrderIdOrderByIdAsc(o.getId()).stream().filter(s -> s.getStatus() == status).forEach(out::add);
        }
        return out;
    }

    private List<Refund> refundsOf(List<CustomerOrder> list, RefundStatus status) {
        if (list.isEmpty()) return List.of();
        return refunds.findByOrderIdIn(list.stream().map(CustomerOrder::getId).toList()).stream()
                .filter(r -> r.getStatus() == status).toList();
    }

    private Customer owner(CustomerOrder o) {
        return customers.findById(o.getCustomerId()).orElse(null);
    }

    private Customer owner(Long orderId) {
        return orders.findById(orderId).map(this::owner).orElse(null);
    }

    private static String first(Customer c) {
        return c == null ? "Someone" : c.getName().split(" ")[0];
    }

    private static <T> T pick(List<T> list) {
        return list.get(rnd().nextInt(list.size()));
    }

    private static ThreadLocalRandom rnd() {
        return ThreadLocalRandom.current();
    }
}
