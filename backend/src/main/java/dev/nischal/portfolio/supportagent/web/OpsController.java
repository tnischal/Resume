package dev.nischal.portfolio.supportagent.web;

import dev.nischal.portfolio.supportagent.domain.*;
import dev.nischal.portfolio.supportagent.domain.Enums.*;
import dev.nischal.portfolio.supportagent.llm.LlmClient;
import dev.nischal.portfolio.supportagent.policy.PolicyRetriever;
import dev.nischal.portfolio.supportagent.risk.RiskEngine;
import dev.nischal.portfolio.supportagent.sandbox.Scenarios;
import dev.nischal.portfolio.supportagent.ticketing.HelpDeskService;
import dev.nischal.portfolio.supportagent.trust.TrustService;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/** Help Desk (human in the loop), Manager / Engineering, Fraud views and playground metadata. */
@RestController
@RequestMapping("/api/p1")
public class OpsController {

    private final TicketRepository tickets;
    private final NotificationRepository notifications;
    private final CustomerRepository customers;
    private final AuditLogRepository audit;
    private final HelpDeskService helpDesk;
    private final PolicyRetriever policies;
    private final LlmClient llm;

    public OpsController(TicketRepository tickets, NotificationRepository notifications, CustomerRepository customers,
                         AuditLogRepository audit, HelpDeskService helpDesk, PolicyRetriever policies, LlmClient llm) {
        this.tickets = tickets;
        this.notifications = notifications;
        this.customers = customers;
        this.audit = audit;
        this.helpDesk = helpDesk;
        this.policies = policies;
        this.llm = llm;
    }

    @GetMapping("/tickets")
    public List<Ticket> tickets(@RequestParam(required = false) TicketQueue queue) {
        return queue == null ? tickets.findAllByOrderByIdDesc() : tickets.findByQueueOrderByIdDesc(queue);
    }

    public record HitlRequest(@Size(max = 2000) String reply, @Size(max = 500) String note) { }

    @PostMapping("/tickets/{id}/approve")
    public HelpDeskService.HitlResult approve(@PathVariable Long id, @RequestBody HitlRequest r) {
        return helpDesk.approve(id, r.reply(), "help-desk-agent");
    }

    @PostMapping("/tickets/{id}/message")
    public HelpDeskService.HitlResult message(@PathVariable Long id, @RequestBody HitlRequest r) {
        return helpDesk.message(id, r.reply(), "help-desk-agent");
    }

    @PostMapping("/tickets/{id}/reject")
    public HelpDeskService.HitlResult reject(@PathVariable Long id, @RequestBody HitlRequest r) {
        return helpDesk.reject(id, r.reply(), r.note(), "help-desk-agent");
    }

    @GetMapping("/notifications")
    public List<Notification> notifications() {
        return notifications.findTop50ByOrderByIdDesc();
    }

    @GetMapping("/audit")
    public List<AuditLog> audit() {
        return audit.findTop100ByOrderByIdDesc();
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        List<Ticket> all = tickets.findAll();
        Map<String, Long> openByQueue = all.stream().filter(t -> t.getStatus() == TicketStatus.OPEN)
                .collect(Collectors.groupingBy(t -> t.getQueue().name(), TreeMap::new, Collectors.counting()));
        Map<String, Long> byStatus = all.stream()
                .collect(Collectors.groupingBy(t -> t.getStatus().name(), TreeMap::new, Collectors.counting()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalTickets", all.size());
        m.put("openByQueue", openByQueue);
        m.put("byStatus", byStatus);
        m.put("criticalOpen", all.stream().filter(t -> t.getStatus() == TicketStatus.OPEN && t.getPriority() == Priority.CRITICAL).count());
        m.put("flaggedCustomers", customers.findByFlaggedTrue().stream()
                .map(c -> Map.of("id", c.getId(), "name", c.getName(), "trustScore", c.getTrustScore())).toList());
        return m;
    }

    @GetMapping("/scenarios")
    public List<Scenarios.Scenario> scenarios() {
        return Scenarios.ALL;
    }

    @GetMapping("/meta")
    public Map<String, Object> meta() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("llmEnabled", llm.available());
        m.put("llmModel", llm.model());
        m.put("policies", policies.all());
        m.put("trustRules", TrustService.RULES);
        m.put("autoApproveLimits", RiskEngine.AUTO_APPROVE_LIMIT);
        return m;
    }
}
