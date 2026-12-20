package dev.nischal.portfolio.project1.api;

import dev.nischal.portfolio.project1.dto.request.NewCustomerRequest;
import dev.nischal.portfolio.project1.dto.request.NewOrderRequest;
import dev.nischal.portfolio.project1.dto.request.NewPaymentRequest;
import dev.nischal.portfolio.project1.dto.request.NewRefundRequest;
import dev.nischal.portfolio.project1.dto.request.NewShipmentRequest;
import dev.nischal.portfolio.project1.dto.request.RefundChangeRequest;
import dev.nischal.portfolio.project1.dto.request.ShipmentChangeRequest;
import dev.nischal.portfolio.project1.dto.request.StatusChangeRequest;
import dev.nischal.portfolio.project1.dto.request.TrustOverrideRequest;
import dev.nischal.portfolio.project1.dto.response.CustomerDetail;
import dev.nischal.portfolio.project1.dto.response.CustomerSummary;
import dev.nischal.portfolio.project1.dto.response.MutationResult;
import dev.nischal.portfolio.project1.dto.response.StoreEnums;
import dev.nischal.portfolio.project1.dto.response.StoreTables;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Payment;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.TrustEvent;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.service.admin.StoreAdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** "Data Admin" view: visitors create and edit store rows and see the DB diff each write caused. */
@RestController
@RequestMapping("/api/p1/admin")
public class DataAdminController {

    private final StoreAdminService admin;

    public DataAdminController(StoreAdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/customers")
    public List<CustomerSummary> customers() {
        return admin.customers();
    }

    @GetMapping("/customers/{id}")
    public CustomerDetail customer(@PathVariable Long id) {
        return admin.customer(id);
    }

    @GetMapping("/tables")
    public StoreTables tables() {
        return admin.tables();
    }

    @GetMapping("/enums")
    public StoreEnums enums() {
        return admin.enums();
    }

    @PostMapping("/customers")
    public MutationResult<CustomerSummary> createCustomer(@Valid @RequestBody NewCustomerRequest r) {
        return admin.createCustomer(r);
    }

    @PostMapping("/customers/{id}/trust-override")
    public MutationResult<TrustEvent> overrideTrust(@PathVariable Long id, @Valid @RequestBody TrustOverrideRequest r) {
        return admin.overrideTrust(id, r);
    }

    @PostMapping("/orders")
    public MutationResult<CustomerOrder> createOrder(@Valid @RequestBody NewOrderRequest r) {
        return admin.createOrder(r);
    }

    @PatchMapping("/orders/{id}")
    public MutationResult<CustomerOrder> updateOrder(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest r) {
        return admin.changeOrderStatus(id, OrderStatus.valueOf(r.status()));
    }

    @PostMapping("/payments")
    public MutationResult<Payment> addPayment(@Valid @RequestBody NewPaymentRequest r) {
        return admin.addPayment(r);
    }

    @PatchMapping("/payments/{id}")
    public MutationResult<Payment> updatePayment(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest r) {
        return admin.changePaymentStatus(id, PaymentStatus.valueOf(r.status()));
    }

    @PostMapping("/shipments")
    public MutationResult<Shipment> addShipment(@Valid @RequestBody NewShipmentRequest r) {
        return admin.addShipment(r);
    }

    @PatchMapping("/shipments/{id}")
    public MutationResult<Shipment> updateShipment(@PathVariable Long id, @Valid @RequestBody ShipmentChangeRequest r) {
        return admin.correctShipment(id, r);
    }

    @PostMapping("/refunds")
    public MutationResult<Refund> createRefund(@Valid @RequestBody NewRefundRequest r) {
        return admin.createRefund(r);
    }

    @PatchMapping("/refunds/{id}")
    public MutationResult<Refund> updateRefund(@PathVariable Long id, @Valid @RequestBody RefundChangeRequest r) {
        return admin.changeRefund(id, r);
    }
}
