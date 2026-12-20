package dev.nischal.portfolio.project1.dto.response;

import dev.nischal.portfolio.project1.entity.*;

import java.util.List;

/** Every live row of the sandbox tables. */
public record StoreTables(List<CustomerSummary> customers, List<CustomerOrder> orders, List<Payment> payments,
                          List<Shipment> shipments, List<Refund> refunds) {
}
