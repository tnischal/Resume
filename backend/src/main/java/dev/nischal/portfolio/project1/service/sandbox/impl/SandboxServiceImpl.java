package dev.nischal.portfolio.project1.service.sandbox.impl;

import dev.nischal.portfolio.project1.dao.AuditDao;
import dev.nischal.portfolio.project1.dao.ChangeTracker;
import dev.nischal.portfolio.project1.dao.ChatDao;
import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dao.NotificationDao;
import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.PaymentDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.dao.TicketDao;
import dev.nischal.portfolio.project1.dao.TrackedDao;
import dev.nischal.portfolio.project1.dao.TrustEventDao;
import dev.nischal.portfolio.project1.dto.response.ResetResult;
import dev.nischal.portfolio.project1.dto.response.Scenario;
import dev.nischal.portfolio.project1.service.agent.SupportAgentService;
import dev.nischal.portfolio.project1.service.sandbox.SandboxService;
import dev.nischal.portfolio.project1.service.sandbox.ScenarioCatalog;
import dev.nischal.portfolio.project1.service.sandbox.seed.DemoDataSeeder;
import dev.nischal.portfolio.project1.service.traffic.TrafficService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Seeds the sandbox on startup and on "Reset sandbox". Never runs in the middle of a traffic tick. */
@Service
public class SandboxServiceImpl implements SandboxService {

    /** Child tables first, so no foreign row is left pointing at a deleted parent. */
    private final List<TrackedDao<?, ?>> wipeOrder;
    private final CustomerDao customers;
    private final DemoDataSeeder seeder;
    private final SupportAgentService agent;
    private final TrafficService traffic;
    private final ChangeTracker tracker;

    public SandboxServiceImpl(ChatDao chat, AuditDao audit, NotificationDao notifications, TicketDao tickets,
                              TrustEventDao trustEvents, RefundDao refunds, ShipmentDao shipments, PaymentDao payments,
                              OrderDao orders, CustomerDao customers, DemoDataSeeder seeder,
                              SupportAgentService agent, TrafficService traffic, ChangeTracker tracker) {
        this.wipeOrder = List.of(chat, audit, notifications, tickets, trustEvents, refunds, shipments, payments, orders, customers);
        this.customers = customers;
        this.seeder = seeder;
        this.agent = agent;
        this.traffic = traffic;
        this.tracker = tracker;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        reset();
    }

    @Override
    @Transactional
    public synchronized ResetResult reset() {
        traffic.runExclusively(() -> {
            tracker.start();
            wipeOrder.forEach(TrackedDao::deleteAll);
            agent.resetConversations();
            seeder.seedPersonas();
            seeder.seedLiveShoppers();
            tracker.drain();
        });
        traffic.warmUp();
        return new ResetResult("reset", customers.count());
    }

    @Override
    public List<Scenario> scenarios() {
        return ScenarioCatalog.ALL;
    }
}
