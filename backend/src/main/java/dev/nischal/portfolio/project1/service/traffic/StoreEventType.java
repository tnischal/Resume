package dev.nischal.portfolio.project1.service.traffic;

import java.util.List;

/**
 * Every kind of store event, with the Kafka topic it would be published on in the distributed system,
 * the service that produces it and the services that consume it.
 */
public enum StoreEventType {
    ORDER_PLACED("orders.created", "order-service", "payment-service", "inventory-service"),
    PAYMENT_CAPTURED("payments.captured", "payment-service", "order-service", "shipping-service"),
    PAYMENT_FAILED("payments.failed", "payment-service", "order-service", "notification-service"),
    SHIPMENT_CREATED("shipments.created", "shipping-service", "order-service", "notification-service"),
    IN_TRANSIT("shipments.updated", "shipping-service", "order-service", "notification-service"),
    DELIVERED("shipments.delivered", "shipping-service", "order-service", "trust-service", "notification-service"),
    SHIPMENT_LOST("shipments.exception", "shipping-service", "order-service", "support-agent"),
    RETURN_REQUESTED("returns.requested", "order-service", "warehouse-service", "refund-service"),
    RETURN_RECEIVED("returns.received", "warehouse-service", "refund-service", "order-service", "trust-service"),
    PARTIAL_REFUND("refunds.approved", "refund-service", "payment-service", "notification-service"),
    REFUND_PROCESSING("refunds.processing", "refund-service", "payment-service"),
    REFUND_COMPLETED("refunds.completed", "payment-service", "order-service", "notification-service");

    private final String topic;
    private final String producer;
    private final List<String> consumers;

    StoreEventType(String topic, String producer, String... consumers) {
        this.topic = topic;
        this.producer = producer;
        this.consumers = List.of(consumers);
    }

    public String topic() { return topic; }

    public String producer() { return producer; }

    public List<String> consumers() { return consumers; }
}
