package dev.nischal.portfolio.project1.dto.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.TrustEvent;

import java.util.List;

/** Customer summary plus orders, trust history and tickets (flattened into one JSON object). */
public record CustomerDetail(@JsonUnwrapped CustomerSummary summary, List<OrderDetail> orders,
                             List<TrustEvent> trustHistory, List<Ticket> tickets) {
}
