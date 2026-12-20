package dev.nischal.portfolio.project1.service.ops.impl;

import dev.nischal.portfolio.project1.dao.AuditDao;
import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dao.TicketDao;
import dev.nischal.portfolio.project1.dto.response.Dashboard;
import dev.nischal.portfolio.project1.dto.response.PlaygroundMeta;
import dev.nischal.portfolio.project1.entity.AuditLog;
import dev.nischal.portfolio.project1.entity.Notification;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.service.llm.LlmClient;
import dev.nischal.portfolio.project1.service.ops.OpsQueryService;
import dev.nischal.portfolio.project1.service.policy.PolicyRetriever;
import dev.nischal.portfolio.project1.service.risk.RiskEngine;
import dev.nischal.portfolio.project1.service.ticket.NotificationService;
import dev.nischal.portfolio.project1.service.trust.TrustRules;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OpsQueryServiceImpl implements OpsQueryService {

    private final TicketDao tickets;
    private final CustomerDao customers;
    private final AuditDao audit;
    private final NotificationService notifications;
    private final PolicyRetriever policies;
    private final LlmClient llm;

    public OpsQueryServiceImpl(TicketDao tickets, CustomerDao customers, AuditDao audit,
                               NotificationService notifications, PolicyRetriever policies, LlmClient llm) {
        this.tickets = tickets;
        this.customers = customers;
        this.audit = audit;
        this.notifications = notifications;
        this.policies = policies;
        this.llm = llm;
    }

    @Override
    public List<Notification> notifications() {
        return notifications.latest();
    }

    @Override
    public List<AuditLog> audit() {
        return audit.latest();
    }

    @Override
    public Dashboard dashboard() {
        List<Ticket> all = tickets.all();
        List<Ticket> open = all.stream().filter(Ticket::isOpen).toList();
        return new Dashboard(
                all.size(),
                countBy(open, t -> t.getQueue().name()),
                countBy(all, t -> t.getStatus().name()),
                open.stream().filter(t -> t.getPriority() == Priority.CRITICAL).count(),
                customers.flagged().stream()
                        .map(c -> new Dashboard.FlaggedCustomer(c.getId(), c.getName(), c.getTrustScore())).toList());
    }

    @Override
    public PlaygroundMeta meta() {
        return new PlaygroundMeta(llm.available(), llm.model(), policies.all(), TrustRules.ALL, RiskEngine.AUTO_APPROVE_LIMIT);
    }

    private static Map<String, Long> countBy(List<Ticket> list, Function<Ticket, String> key) {
        return list.stream().collect(Collectors.groupingBy(key, TreeMap::new, Collectors.counting()));
    }
}
