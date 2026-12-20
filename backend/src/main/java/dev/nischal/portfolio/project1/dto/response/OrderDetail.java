package dev.nischal.portfolio.project1.dto.response;

import dev.nischal.portfolio.project1.entity.*;

import java.util.List;

/** An order with everything attached to it. */
public record OrderDetail(CustomerOrder order, List<Payment> payments, List<Shipment> shipments, List<Refund> refunds) {
}
