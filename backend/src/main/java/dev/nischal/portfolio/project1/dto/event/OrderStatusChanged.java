package dev.nischal.portfolio.project1.dto.event;

import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;

/**
 * Published (in-process, synchronously) whenever an order changes status. In the real distributed
 * system this is the {@code orders.status-changed} Kafka topic; here Spring application events play
 * that role so listeners such as the Trust Score stay decoupled from the order DAO.
 */
public record OrderStatusChanged(CustomerOrder order, OrderStatus from, OrderStatus to, String actor) {
}
