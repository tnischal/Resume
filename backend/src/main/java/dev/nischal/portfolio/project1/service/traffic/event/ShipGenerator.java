package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.service.traffic.StoreCatalog;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import org.springframework.stereotype.Component;

import java.util.random.RandomGenerator;

import static dev.nischal.portfolio.project1.service.traffic.event.PurchaseGenerator.ACTOR;
import static dev.nischal.portfolio.project1.service.traffic.event.TrafficEventGenerator.pick;

/** A paid order gets a shipping label. */
@Component
class ShipGenerator implements TrafficEventGenerator {

    private final ShipmentDao shipments;
    private final OrderDao orders;
    private final TrafficEventLog feed;

    ShipGenerator(ShipmentDao shipments, OrderDao orders, TrafficEventLog feed) {
        this.shipments = shipments;
        this.orders = orders;
        this.feed = feed;
    }

    @Override
    public int weight() {
        return 4;
    }

    @Override
    public boolean applicable(StoreSnapshot s, int maxOrders) {
        return !s.ordersIn(OrderStatus.PAID).isEmpty();
    }

    @Override
    public void generate(StoreSnapshot s, RandomGenerator random) {
        CustomerOrder o = pick(s.ordersIn(OrderStatus.PAID), random);
        shipments.create(o.getId(), ShipmentStatus.LABEL_CREATED, ProofOfDelivery.NONE, pick(StoreCatalog.CARRIERS, random),
                null, null, ACTOR);
        orders.updateStatus(o, OrderStatus.SHIPPED, ACTOR);
        feed.publish(StoreEventType.SHIPMENT_CREATED, s.ownerOf(o.getId()), o.getId(),
                "Label created for #" + o.getId() + " (" + o.getItem() + ")");
    }
}
