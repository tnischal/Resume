package dev.nischal.portfolio.project1.service.admin.impl;

import dev.nischal.portfolio.common.util.Dates;
import dev.nischal.portfolio.common.util.Text;
import dev.nischal.portfolio.project1.dao.ChangeTracker;
import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.PaymentDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.dao.TicketDao;
import dev.nischal.portfolio.project1.dto.request.NewCustomerRequest;
import dev.nischal.portfolio.project1.dto.request.NewOrderRequest;
import dev.nischal.portfolio.project1.dto.request.NewPaymentRequest;
import dev.nischal.portfolio.project1.dto.request.NewRefundRequest;
import dev.nischal.portfolio.project1.dto.request.NewShipmentRequest;
import dev.nischal.portfolio.project1.dto.request.RefundChangeRequest;
import dev.nischal.portfolio.project1.dto.request.ShipmentChangeRequest;
import dev.nischal.portfolio.project1.dto.request.TrustOverrideRequest;
import dev.nischal.portfolio.project1.dto.response.CustomerDetail;
import dev.nischal.portfolio.project1.dto.response.CustomerSummary;
import dev.nischal.portfolio.project1.dto.response.MutationResult;
import dev.nischal.portfolio.project1.dto.response.OrderDetail;
import dev.nischal.portfolio.project1.dto.response.StoreEnums;
import dev.nischal.portfolio.project1.dto.response.StoreTables;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Payment;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.TrustEvent;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.service.admin.CustomerMapper;
import dev.nischal.portfolio.project1.service.admin.StoreAdminService;
import dev.nischal.portfolio.project1.service.store.OrderLifecycleService;
import dev.nischal.portfolio.project1.service.trust.TrustService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class StoreAdminServiceImpl implements StoreAdminService {

    private static final String ACTOR = "data-admin";
    private static final String HELP_DESK = "help-desk";
    private static final String DEFAULT_REFUND_REASON = "Created in playground";

    private final CustomerDao customers;
    private final OrderDao orders;
    private final PaymentDao payments;
    private final ShipmentDao shipments;
    private final RefundDao refunds;
    private final TicketDao tickets;
    private final OrderLifecycleService store;
    private final TrustService trust;
    private final CustomerMapper mapper;
    private final ChangeTracker tracker;

    public StoreAdminServiceImpl(CustomerDao customers, OrderDao orders, PaymentDao payments, ShipmentDao shipments,
                                 RefundDao refunds, TicketDao tickets, OrderLifecycleService store, TrustService trust,
                                 CustomerMapper mapper, ChangeTracker tracker) {
        this.customers = customers;
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
        this.tickets = tickets;
        this.store = store;
        this.trust = trust;
        this.mapper = mapper;
        this.tracker = tracker;
    }

    // ---------------------------------------------------------------- reads

    @Override
    public List<CustomerSummary> customers() {
        return customers.allById().stream().map(mapper::toSummary).toList();
    }

    @Override
    public CustomerDetail customer(Long id) {
        Customer c = customers.get(id);
        List<OrderDetail> orderDetails = orders.byCustomer(id).stream()
                .map(o -> new OrderDetail(o, payments.byOrder(o.getId()), shipments.byOrder(o.getId()), refunds.byOrder(o.getId())))
                .toList();
        return new CustomerDetail(mapper.toSummary(c), orderDetails, trust.history(id), tickets.byCustomer(id));
    }

    @Override
    public StoreTables tables() {
        return new StoreTables(customers(), orders.findAllSortedById(), payments.findAllSortedById(),
                shipments.findAllSortedById(), refunds.findAllSortedById());
    }

    @Override
    public StoreEnums enums() {
        return StoreEnums.all();
    }

    // ---------------------------------------------------------------- writes

    @Override
    @Transactional
    public MutationResult<CustomerSummary> createCustomer(NewCustomerRequest r) {
        return tracker.capture(() -> {
            String slug = r.name().toLowerCase().replaceAll("[^a-z]+", ".");
            Customer c = store.registerCustomer(r.name(), slug + "@example.com", r.accountAgeDays(),
                    "Visitor: " + r.name(), "Created in the playground.", false);
            return mapper.toSummary(c);
        });
    }

    @Override
    @Transactional
    public MutationResult<CustomerOrder> createOrder(NewOrderRequest r) {
        return tracker.capture(() -> store.placeOrder(null, r.customerId(), r.item(), r.amount(), r.orderStatus(),
                r.paymentStatus(), r.shipmentStatus(), r.proofOfDelivery(), r.daysAgo(), ACTOR));
    }

    @Override
    @Transactional
    public MutationResult<CustomerOrder> changeOrderStatus(Long orderId, OrderStatus status) {
        return tracker.capture(() -> orders.updateStatus(orders.get(orderId), status, ACTOR));
    }

    @Override
    @Transactional
    public MutationResult<Payment> addPayment(NewPaymentRequest r) {
        return tracker.capture(() -> {
            orders.get(r.orderId());
            PaymentStatus status = r.status() == null ? PaymentStatus.CAPTURED : r.status();
            return payments.create(r.orderId(), r.amount(), status, Instant.now());
        });
    }

    @Override
    @Transactional
    public MutationResult<Payment> changePaymentStatus(Long paymentId, PaymentStatus status) {
        return tracker.capture(() -> payments.updateStatus(payments.get(paymentId), status, ACTOR));
    }

    @Override
    @Transactional
    public MutationResult<Shipment> addShipment(NewShipmentRequest r) {
        return tracker.capture(() -> {
            orders.get(r.orderId());
            return shipments.create(r.orderId(), r.status(), r.proofOfDelivery(), r.carrier(), null, null, ACTOR);
        });
    }

    @Override
    @Transactional
    public MutationResult<Shipment> correctShipment(Long shipmentId, ShipmentChangeRequest r) {
        return tracker.capture(() -> {
            Instant scanAt = r.lastScanDaysAgo() == null ? null : Dates.daysAgo(r.lastScanDaysAgo());
            return shipments.scan(shipments.get(shipmentId), r.status(), r.proofOfDelivery(), scanAt, null, ACTOR);
        });
    }

    @Override
    @Transactional
    public MutationResult<Refund> createRefund(NewRefundRequest r) {
        return tracker.capture(() -> {
            orders.get(r.orderId());
            String reason = r.reason() == null ? DEFAULT_REFUND_REASON : r.reason();
            return refunds.create(r.orderId(), r.amount(), r.status(), reason, Text.blankToNull(r.errorCode()), Instant.now(), ACTOR);
        });
    }

    @Override
    @Transactional
    public MutationResult<Refund> changeRefund(Long refundId, RefundChangeRequest r) {
        return tracker.capture(() -> refunds.updateStatus(refunds.get(refundId), r.status(), Text.blankToNull(r.errorCode()), ACTOR));
    }

    @Override
    @Transactional
    public MutationResult<TrustEvent> overrideTrust(Long customerId, TrustOverrideRequest r) {
        return tracker.capture(() -> trust.override(customers.get(customerId), r.score(), r.note(), HELP_DESK));
    }
}
