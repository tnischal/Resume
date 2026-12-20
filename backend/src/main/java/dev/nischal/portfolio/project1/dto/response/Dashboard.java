package dev.nischal.portfolio.project1.dto.response;

import java.util.List;
import java.util.Map;

/** Manager view: ticket counts and flagged accounts. */
public record Dashboard(long totalTickets, Map<String, Long> openByQueue, Map<String, Long> byStatus, long criticalOpen,
                        List<FlaggedCustomer> flaggedCustomers) {

    public record FlaggedCustomer(Long id, String name, int trustScore) { }
}
