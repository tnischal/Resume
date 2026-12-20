package dev.nischal.portfolio.project1.service.admin;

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
import dev.nischal.portfolio.project1.dto.response.StoreEnums;
import dev.nischal.portfolio.project1.dto.response.StoreTables;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Payment;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.TrustEvent;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;

import java.util.List;

/** "Data Admin": visitors read and edit the store tables. Every write returns the row-level DB diff. */
public interface StoreAdminService {

    List<CustomerSummary> customers();

    CustomerDetail customer(Long id);

    StoreTables tables();

    StoreEnums enums();

    MutationResult<CustomerSummary> createCustomer(NewCustomerRequest request);

    MutationResult<CustomerOrder> createOrder(NewOrderRequest request);

    MutationResult<CustomerOrder> changeOrderStatus(Long orderId, OrderStatus status);

    MutationResult<Payment> addPayment(NewPaymentRequest request);

    MutationResult<Payment> changePaymentStatus(Long paymentId, PaymentStatus status);

    MutationResult<Shipment> addShipment(NewShipmentRequest request);

    MutationResult<Shipment> correctShipment(Long shipmentId, ShipmentChangeRequest request);

    MutationResult<Refund> createRefund(NewRefundRequest request);

    MutationResult<Refund> changeRefund(Long refundId, RefundChangeRequest request);

    MutationResult<TrustEvent> overrideTrust(Long customerId, TrustOverrideRequest request);
}
