package dev.nischal.portfolio.project1.service.traffic.impl;

import dev.nischal.portfolio.project1.config.TrafficProperties;
import dev.nischal.portfolio.project1.dao.ChangeTracker;
import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.dto.response.TrafficFeed;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import dev.nischal.portfolio.project1.service.traffic.TrafficService;
import dev.nischal.portfolio.project1.service.traffic.event.TrafficEventGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.random.RandomGenerator;

/**
 * Every few seconds one random thing happens to one of the live shoppers, the way it would
 * in a real shop. What can happen is defined by the {@link TrafficEventGenerator} beans; this
 * class only schedules, picks one by weight and keeps ticks from overlapping a sandbox reset.
 * It idles when nobody has looked at the feed for a while, and stops creating orders past a cap.
 */
@Slf4j
@Service
public class TrafficSimulator implements TrafficService {

    private final List<TrafficEventGenerator> generators;
    private final TrafficEventLog feed;
    private final CustomerDao customers;
    private final OrderDao orders;
    private final ShipmentDao shipments;
    private final RefundDao refunds;
    private final ChangeTracker tracker;
    private final TrafficProperties props;
    private final RandomGenerator random;

    private final ReentrantLock lock = new ReentrantLock();
    private volatile boolean running = true;
    private volatile long lastViewedAt = 0;

    public TrafficSimulator(List<TrafficEventGenerator> generators,
                            TrafficEventLog feed,
                            CustomerDao customers, OrderDao orders, ShipmentDao shipments, RefundDao refunds,
                            ChangeTracker tracker, TrafficProperties props, RandomGenerator random) {
        this.generators = generators;
        this.feed = feed;
        this.customers = customers;
        this.orders = orders;
        this.shipments = shipments;
        this.refunds = refunds;
        this.tracker = tracker;
        this.props = props;
        this.random = random;
    }

    @Scheduled(initialDelayString = "${app.traffic.interval-ms}", fixedDelayString = "${app.traffic.interval-ms}")
    public void scheduledTick() {
        if (!props.enabled() || !running || isIdle() || !lock.tryLock()) return;
        try {
            tick();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public TrafficFeed feed(long afterId) {
        lastViewedAt = System.currentTimeMillis();
        return new TrafficFeed(running, feed.lastId(), feed.after(afterId), feed.counts());
    }

    @Override
    public TrafficFeed pause() {
        running = false;
        return feed(Long.MAX_VALUE);
    }

    @Override
    public TrafficFeed resume() {
        running = true;
        return feed(Long.MAX_VALUE);
    }

    @Override
    public void warmUp() {
        runExclusively(() -> {
            feed.clear();
            for (int i = 0; i < props.warmUpEvents(); i++) tick();
        });
    }

    @Override
    public void runExclusively(Runnable work) {
        lock.lock();
        try {
            work.run();
        } finally {
            lock.unlock();
        }
    }

    private boolean isIdle() {
        return System.currentTimeMillis() - lastViewedAt > props.idlePauseMs();
    }

    private void tick() {
        tracker.start();
        try {
            StoreSnapshot store = snapshot();
            List<TrafficEventGenerator> candidates = generators.stream()
                    .filter(g -> g.applicable(store, props.maxOrders())).toList();
            if (!candidates.isEmpty()) pickByWeight(candidates).generate(store, random);
        } catch (RuntimeException e) {
            // A row a visitor just edited may have moved under us; skip this tick.
            log.debug("Traffic tick skipped: {}", e.getMessage());
        } finally {
            tracker.drain();
        }
    }

    private StoreSnapshot snapshot() {
        List<Customer> shoppers = customers.byPersona(LIVE_SHOPPER);
        List<CustomerOrder> shopperOrders = orders.byCustomers(shoppers.stream().map(Customer::getId).toList());
        List<Long> orderIds = shopperOrders.stream().map(CustomerOrder::getId).toList();
        return new StoreSnapshot(shoppers, shopperOrders, shipments.byOrders(orderIds), refunds.byOrders(orderIds));
    }

    private TrafficEventGenerator pickByWeight(List<TrafficEventGenerator> candidates) {
        int roll = random.nextInt(candidates.stream().mapToInt(TrafficEventGenerator::weight).sum());
        for (TrafficEventGenerator g : candidates) {
            roll -= g.weight();
            if (roll < 0) return g;
        }
        return candidates.getLast();
    }
}
