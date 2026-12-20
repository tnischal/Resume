package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.service.store.OrderLifecycleService;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.random.RandomGenerator;

import static dev.nischal.portfolio.project1.service.traffic.event.PurchaseGenerator.ACTOR;
import static dev.nischal.portfolio.project1.service.traffic.event.TrafficEventGenerator.pick;

/** Minor damage: the shopper keeps the item and gets 15-30% back. */
@Component
class PartialCreditGenerator implements TrafficEventGenerator {

    private final OrderLifecycleService store;
    private final TrafficEventLog feed;

    PartialCreditGenerator(OrderLifecycleService store, TrafficEventLog feed) {
        this.store = store;
        this.feed = feed;
    }

    @Override
    public int weight() {
        return 1;
    }

    @Override
    public boolean applicable(StoreSnapshot s, int maxOrders) {
        return !s.deliveredWithoutRefund().isEmpty();
    }

    @Override
    public void generate(StoreSnapshot s, RandomGenerator random) {
        CustomerOrder o = pick(s.deliveredWithoutRefund(), random);
        BigDecimal credit = o.getAmount().multiply(BigDecimal.valueOf(random.nextInt(15, 31)))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        store.approveRefund(o.getId(), credit, "Partial credit: minor damage (photo verified)", ACTOR);
        feed.publish(StoreEventType.PARTIAL_REFUND, s.ownerOf(o.getId()), o.getId(),
                Money.usd(credit) + " partial credit on #" + o.getId() + " (minor damage, kept item)");
    }
}
