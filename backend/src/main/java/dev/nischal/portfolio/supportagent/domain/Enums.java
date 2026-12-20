package dev.nischal.portfolio.supportagent.domain;

/** All status enums for the support-agent module, kept together so the state machine is easy to read. */
public final class Enums {
    private Enums() {}

    public enum OrderStatus { PLACED, PAID, SHIPPED, DELIVERED, RETURN_REQUESTED, RETURNED, CANCELLED }

    public enum PaymentStatus { AUTHORIZED, CAPTURED, FAILED, PARTIALLY_REFUNDED, REFUNDED }

    public enum ShipmentStatus { LABEL_CREATED, IN_TRANSIT, DELIVERED, LOST, RETURN_IN_TRANSIT, RETURN_RECEIVED }

    public enum ProofOfDelivery { NONE, PHOTO, SIGNATURE }

    public enum RefundStatus { REQUESTED, PENDING_WAREHOUSE, APPROVED, PROCESSING, COMPLETED, FAILED, DENIED }

    public enum TicketQueue { HELP_DESK, WAREHOUSE, ENGINEERING, FRAUD }

    public enum TicketStatus { OPEN, APPROVED, REJECTED, RESOLVED }

    public enum Priority { LOW, MEDIUM, HIGH, CRITICAL }

    public enum Audience { HELP_DESK, MANAGER, ENGINEERING, FRAUD, WAREHOUSE }

    public enum ChatRole { CUSTOMER, BOT, AGENT }
}
