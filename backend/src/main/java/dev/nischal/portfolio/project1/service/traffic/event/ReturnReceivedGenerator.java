package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.service.store.OrderLifecycleService;
import dev.nischal.portfolio.project1.service.traffic.StoreCatalog;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.random.RandomGenerator;

import static dev.nischal.portfolio.project1.service.traffic.event.PurchaseGenerator.ACTOR;
import static dev.nischal.portfolio.project1.service.traffic.event.TrafficEventGenerator.pick;

/** The warehouse scans a return in: refund approved, payment refunded, order RETURNED (trust hook fires). */
@Component
class ReturnReceivedGenerator implements TrafficEventGenerator {

    private final ShipmentDao shipments;
    private final RefundDao refunds;
    private final OrderDao orders;
    private final OrderLifecycleService store;
    private final TrafficEventLog feed;

    ReturnReceivedGenerator(ShipmentDao shipments, RefundDao refunds, OrderDao orders, OrderLifecycleService store, TrafficEventLog feed) {
        this.shipments = shipments;
        this.refunds = refunds;
        this.orders = orders;
        this.store = store;
        this.feed = feed;
    }

    @Override
    public int weight() {
        return 3;
    }

    @Override
    public boolean applicable(StoreSnapshot s, int maxOrders) {
        return !s.shipmentsIn(ShipmentStatus.RETURN_IN_TRANSIT).isEmpty();
    }

    @Override
    public void generate(StoreSnapshot s, RandomGenerator random) {
        Shipment sh = pick(s.shipmentsIn(ShipmentStatus.RETURN_IN_TRANSIT), random);
        Long orderId = sh.getOrderId();
        shipments.scan(sh, ShipmentStatus.RETURN_RECEIVED, null, Instant.now(), StoreCatalog.RETURNS_WAREHOUSE, ACTOR);
        refunds.byOrder(orderId).stream().filter(r -> r.getStatus() == RefundStatus.PENDING_WAREHOUSE).findFirst()
                .ifPresent(r -> {
                    refunds.updateStatus(r, RefundStatus.APPROVED, null, ACTOR);
                    store.markPaymentRefunded(orderId, ACTOR);
                });
        orders.updateStatus(s.order(orderId), OrderStatus.RETURNED, ACTOR);
        feed.publish(StoreEventType.RETURN_RECEIVED, s.ownerOf(orderId), orderId,
                "Warehouse received #" + orderId + "; refund approved; trust adjusted");
    }
}
