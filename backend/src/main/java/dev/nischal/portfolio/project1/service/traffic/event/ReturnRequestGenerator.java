package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.service.traffic.StoreCatalog;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.random.RandomGenerator;

import static dev.nischal.portfolio.project1.service.traffic.event.PurchaseGenerator.ACTOR;
import static dev.nischal.portfolio.project1.service.traffic.event.TrafficEventGenerator.pick;

/** A shopper sends a delivered item back; the refund waits for the warehouse. */
@Component
class ReturnRequestGenerator implements TrafficEventGenerator {

    private final RefundDao refunds;
    private final OrderDao orders;
    private final ShipmentDao shipments;
    private final TrafficEventLog feed;

    ReturnRequestGenerator(RefundDao refunds, OrderDao orders, ShipmentDao shipments, TrafficEventLog feed) {
        this.refunds = refunds;
        this.orders = orders;
        this.shipments = shipments;
        this.feed = feed;
    }

    @Override
    public int weight() {
        return 2;
    }

    @Override
    public boolean applicable(StoreSnapshot s, int maxOrders) {
        return !s.deliveredWithoutRefund().isEmpty();
    }

    @Override
    public void generate(StoreSnapshot s, RandomGenerator random) {
        CustomerOrder o = pick(s.deliveredWithoutRefund(), random);
        String reason = pick(StoreCatalog.RETURN_REASONS, random);
        refunds.create(o.getId(), o.getAmount(), RefundStatus.PENDING_WAREHOUSE, "Return: " + reason, null, null, ACTOR);
        orders.updateStatus(o, OrderStatus.RETURN_REQUESTED, ACTOR);
        shipments.firstFor(o.getId()).ifPresent(sh ->
                shipments.scan(sh, ShipmentStatus.RETURN_IN_TRANSIT, null, Instant.now(), "Return label scanned", ACTOR));
        Customer c = s.ownerOf(o.getId());
        feed.publish(StoreEventType.RETURN_REQUESTED, c, o.getId(),
                (c == null ? "Someone" : c.firstName()) + " is returning " + o.getItem() + ": " + reason.toLowerCase());
    }
}
