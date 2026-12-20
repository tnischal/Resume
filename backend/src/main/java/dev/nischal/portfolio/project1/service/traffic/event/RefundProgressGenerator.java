package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;

import java.util.random.RandomGenerator;

import static dev.nischal.portfolio.project1.service.traffic.event.PurchaseGenerator.ACTOR;
import static dev.nischal.portfolio.project1.service.traffic.event.TrafficEventGenerator.pick;

/**
 * Moves a refund one step along its workflow ({@code from -> to}). Two concrete subclasses cover
 * APPROVED -> PROCESSING and PROCESSING -> COMPLETED; the shared logic lives here once.
 */
abstract class RefundProgressGenerator implements TrafficEventGenerator {

    private final RefundStatus from;
    private final RefundStatus to;
    private final StoreEventType type;
    private final RefundDao refunds;
    private final TrafficEventLog feed;

    RefundProgressGenerator(RefundStatus from, RefundStatus to, StoreEventType type, RefundDao refunds, TrafficEventLog feed) {
        this.from = from;
        this.to = to;
        this.type = type;
        this.refunds = refunds;
        this.feed = feed;
    }

    @Override
    public int weight() {
        return 3;
    }

    @Override
    public boolean applicable(StoreSnapshot s, int maxOrders) {
        return !s.refundsIn(from).isEmpty();
    }

    @Override
    public void generate(StoreSnapshot s, RandomGenerator random) {
        Refund r = pick(s.refundsIn(from), random);
        refunds.updateStatus(r, to, null, ACTOR);
        feed.publish(type, s.ownerOf(r.getOrderId()), r.getOrderId(), describe(Money.usd(r.getAmount()), r.getOrderId()));
    }

    protected abstract String describe(String amount, Long orderId);
}
