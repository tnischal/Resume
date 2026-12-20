package dev.nischal.portfolio.supportagent.web;

import dev.nischal.portfolio.supportagent.domain.*;
import dev.nischal.portfolio.supportagent.domain.Enums.*;
import dev.nischal.portfolio.supportagent.sandbox.DataService;
import dev.nischal.portfolio.supportagent.sandbox.SeedService;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import dev.nischal.portfolio.supportagent.trust.TrustService;
import dev.nischal.portfolio.supportagent.trust.TrustTier;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Supplier;

/** "Data Admin" view: visitors create and edit orders, payments, shipments and refunds, and see the DB diff. */
@RestController
@RequestMapping("/api/p1/admin")
public class AdminController {

    private static final String ACTOR = "data-admin";

    private final DataService data;
    private final SeedService seed;
    private final TrustService trust;
    private final ChangeTracker tracker;
    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final ShipmentRepository shipments;
    private final RefundRepository refunds;
    private final TicketRepository tickets;

    public AdminController(DataService data, SeedService seed, TrustService trust, ChangeTracker tracker,
                           CustomerRepository customers, OrderRepository orders, PaymentRepository payments,
                           ShipmentRepository shipments, RefundRepository refunds, TicketRepository tickets) {
        this.data = data;
        this.seed = seed;
        this.trust = trust;
        this.tracker = tracker;
        this.customers = customers;
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
        this.tickets = tickets;
    }

    // ---------- reads ----------

    @GetMapping("/customers")
    public List<Map<String, Object>> customers() {
        return customers.findAllByOrderByIdAsc().stream().map(this::customerSummary).toList();
    }

    @GetMapping("/customers/{id}")
    public Map<String, Object> customer(@PathVariable Long id) {
        Customer c = data.customer(id);
        List<Map<String, Object>> orderViews = new ArrayList<>();
        for (CustomerOrder o : orders.findByCustomerIdOrderByCreatedAtDesc(id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("order", o);
            m.put("payments", payments.findByOrderIdOrderByIdAsc(o.getId()));
            m.put("shipments", shipments.findByOrderIdOrderByIdAsc(o.getId()));
            m.put("refunds", refunds.findByOrderIdOrderByIdAsc(o.getId()));
            orderViews.add(m);
        }
        Map<String, Object> out = customerSummary(c);
        out.put("orders", orderViews);
        out.put("trustHistory", trust.history(id));
        out.put("tickets", tickets.findByCustomerIdOrderByIdDesc(id));
        return out;
    }

    /** Every live row of the playground tables, for the "Playground data" section. */
    @GetMapping("/tables")
    public Map<String, Object> tables() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("customers", customers.findAllByOrderByIdAsc().stream().map(this::customerSummary).toList());
        m.put("orders", orders.findAll(org.springframework.data.domain.Sort.by("id")));
        m.put("payments", payments.findAll(org.springframework.data.domain.Sort.by("id")));
        m.put("shipments", shipments.findAll(org.springframework.data.domain.Sort.by("id")));
        m.put("refunds", refunds.findAll(org.springframework.data.domain.Sort.by("id")));
        return m;
    }

    @GetMapping("/enums")
    public Map<String, Object> enums() {
        return Map.of(
                "orderStatus", OrderStatus.values(),
                "paymentStatus", PaymentStatus.values(),
                "shipmentStatus", ShipmentStatus.values(),
                "proofOfDelivery", ProofOfDelivery.values(),
                "refundStatus", RefundStatus.values());
    }

    // ---------- writes (each returns the DB diff) ----------

    public record NewCustomer(@NotBlank @Size(max = 60) String name, @Min(0) @Max(3650) int accountAgeDays) { }

    @PostMapping("/customers")
    public Map<String, Object> createCustomer(@Valid @RequestBody NewCustomer req) {
        return tracked(() -> {
            String slug = req.name().toLowerCase().replaceAll("[^a-z]+", ".");
            return customerSummary(data.createCustomer(req.name(), slug + "@example.com", req.accountAgeDays(),
                    "Visitor: " + req.name(), "Created in the playground."));
        });
    }

    public record NewOrder(@NotNull Long customerId, @NotBlank @Size(max = 80) String item,
                           @NotNull @DecimalMin("0.01") @DecimalMax("20000") BigDecimal amount,
                           @NotNull OrderStatus orderStatus, PaymentStatus paymentStatus,
                           ShipmentStatus shipmentStatus, ProofOfDelivery proofOfDelivery,
                           @Min(0) @Max(400) int daysAgo) { }

    @PostMapping("/orders")
    public Map<String, Object> createOrder(@Valid @RequestBody NewOrder r) {
        return tracked(() -> data.createOrder(r.customerId(), r.item(), r.amount(), r.orderStatus(), r.paymentStatus(),
                r.shipmentStatus(), r.proofOfDelivery(), r.daysAgo(), ACTOR));
    }

    public record StatusChange(@NotNull String status) { }

    @PatchMapping("/orders/{id}")
    public Map<String, Object> updateOrder(@PathVariable Long id, @Valid @RequestBody StatusChange r) {
        return tracked(() -> data.updateOrderStatus(id, OrderStatus.valueOf(r.status()), ACTOR));
    }

    @PatchMapping("/payments/{id}")
    public Map<String, Object> updatePayment(@PathVariable Long id, @Valid @RequestBody StatusChange r) {
        return tracked(() -> data.updatePayment(id, PaymentStatus.valueOf(r.status()), ACTOR));
    }

    public record NewPayment(@NotNull Long orderId, @NotNull @DecimalMin("0.01") BigDecimal amount, PaymentStatus status) { }

    @PostMapping("/payments")
    public Map<String, Object> addPayment(@Valid @RequestBody NewPayment r) {
        return tracked(() -> {
            data.order(r.orderId());
            return data.addPayment(r.orderId(), r.amount(), r.status() == null ? PaymentStatus.CAPTURED : r.status(), Instant.now());
        });
    }

    public record NewShipment(@NotNull Long orderId, @NotNull ShipmentStatus status, ProofOfDelivery proofOfDelivery,
                              @Size(max = 20) String carrier) { }

    @PostMapping("/shipments")
    public Map<String, Object> addShipment(@Valid @RequestBody NewShipment r) {
        return tracked(() -> data.addShipment(r.orderId(), r.status(), r.proofOfDelivery(), r.carrier(), ACTOR));
    }

    public record ShipmentChange(ShipmentStatus status, ProofOfDelivery proofOfDelivery, @Min(0) @Max(60) Integer lastScanDaysAgo) { }

    @PatchMapping("/shipments/{id}")
    public Map<String, Object> updateShipment(@PathVariable Long id, @Valid @RequestBody ShipmentChange r) {
        return tracked(() -> data.updateShipment(id, r.status(), r.proofOfDelivery(), r.lastScanDaysAgo(), ACTOR));
    }

    public record NewRefund(@NotNull Long orderId, @NotNull @DecimalMin("0.01") BigDecimal amount,
                            @NotNull RefundStatus status, @Size(max = 120) String reason, @Size(max = 40) String errorCode) { }

    @PostMapping("/refunds")
    public Map<String, Object> createRefund(@Valid @RequestBody NewRefund r) {
        return tracked(() -> data.createRefund(r.orderId(), r.amount(), r.status(),
                r.reason() == null ? "Created in playground" : r.reason(), blankToNull(r.errorCode()), ACTOR));
    }

    public record RefundChange(@NotNull RefundStatus status, @Size(max = 40) String errorCode) { }

    @PatchMapping("/refunds/{id}")
    public Map<String, Object> updateRefund(@PathVariable Long id, @Valid @RequestBody RefundChange r) {
        return tracked(() -> data.updateRefund(id, r.status(), blankToNull(r.errorCode()), ACTOR));
    }

    public record TrustOverride(@Min(0) @Max(100) int score, @NotBlank @Size(max = 200) String note) { }

    @PostMapping("/customers/{id}/trust-override")
    public Map<String, Object> overrideTrust(@PathVariable Long id, @Valid @RequestBody TrustOverride r) {
        return tracked(() -> trust.override(data.customer(id), r.score(), r.note(), "help-desk"));
    }

    @PostMapping("/sandbox/reset")
    public Map<String, Object> reset() {
        seed.reset();
        return Map.of("status", "reset", "customers", customers.count());
    }

    // ---------- helpers ----------

    private Map<String, Object> tracked(Supplier<Object> action) {
        tracker.start();
        Object result = action.get();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("result", result);
        out.put("dbChanges", tracker.drain());
        return out;
    }

    private Map<String, Object> customerSummary(Customer c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("persona", c.getPersona());
        m.put("personaHint", c.getPersonaHint());
        m.put("trustScore", c.getTrustScore());
        m.put("trustTier", TrustTier.of(c.getTrustScore()));
        m.put("flagged", c.isFlagged());
        m.put("vip", c.isVip());
        m.put("accountAgeDays", Duration.between(c.getCreatedAt(), Instant.now()).toDays());
        m.put("orderCount", orders.findByCustomerIdOrderByCreatedAtDesc(c.getId()).size());
        return m;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
