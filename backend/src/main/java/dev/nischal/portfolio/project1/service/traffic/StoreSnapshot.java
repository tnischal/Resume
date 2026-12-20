package dev.nischal.portfolio.project1.service.traffic;

import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** The live shoppers' rows, loaded once per tick so every event generator decides from the same picture. */
public record StoreSnapshot(List<Customer> shoppers, List<CustomerOrder> orders, List<Shipment> shipments, List<Refund> refunds) {

    public List<CustomerOrder> ordersIn(OrderStatus status) {
        return orders.stream().filter(o -> o.getStatus() == status).toList();
    }

    public List<Shipment> shipmentsIn(ShipmentStatus status) {
        return shipments.stream().filter(s -> s.getStatus() == status).toList();
    }

    public List<Refund> refundsIn(RefundStatus status) {
        return refunds.stream().filter(r -> r.getStatus() == status).toList();
    }

    /** Delivered orders with no refund yet (candidates for a return or partial credit). */
    public List<CustomerOrder> deliveredWithoutRefund() {
        Set<Long> refunded = refunds.stream().map(Refund::getOrderId).collect(Collectors.toSet());
        return ordersIn(OrderStatus.DELIVERED).stream().filter(o -> !refunded.contains(o.getId())).toList();
    }

    public Customer ownerOf(Long orderId) {
        Map<Long, Long> ownerByOrder = orders.stream().collect(Collectors.toMap(CustomerOrder::getId, CustomerOrder::getCustomerId));
        Long customerId = ownerByOrder.get(orderId);
        return shoppers.stream().filter(c -> c.getId().equals(customerId)).findFirst().orElse(null);
    }

    public CustomerOrder order(Long orderId) {
        return orders.stream().filter(o -> o.getId().equals(orderId)).findFirst().orElse(null);
    }
}
