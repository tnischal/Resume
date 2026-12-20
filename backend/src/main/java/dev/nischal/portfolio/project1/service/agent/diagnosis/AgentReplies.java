package dev.nischal.portfolio.project1.service.agent.diagnosis;

/** Wording shared by several decisions. */
final class AgentReplies {
    private AgentReplies() { }

    static final String SLA = "within 24 hours";

    /** " #1042" or "" when no order is resolved, so sentences read "order #1042" / "order". */
    static String orderRef(Long orderId) {
        return orderId == null ? "" : " #" + orderId;
    }
}
