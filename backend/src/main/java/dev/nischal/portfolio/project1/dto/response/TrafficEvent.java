package dev.nischal.portfolio.project1.dto.response;

import java.time.Instant;
import java.util.List;

/** One background store event, named after the Kafka topic it would be published on. */
public record TrafficEvent(long id, Instant at, String customer, Long customerId, Long orderId, String type,
                           String topic, String producer, List<String> consumers, String text) {
}
