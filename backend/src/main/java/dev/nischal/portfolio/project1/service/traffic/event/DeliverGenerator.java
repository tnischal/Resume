package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.random.RandomGenerator;

import static dev.nischal.portfolio.project1.service.traffic.event.PurchaseGenerator.ACTOR;
import static dev.nischal.portfolio.project1.service.traffic.event.TrafficEventGenerator.pick;

/** A parcel in transit is delivered (usually with photo or signature proof), or occasionally lost. */
@Component
class DeliverGenerator implements TrafficEventGenerator {

    private static final int LOST_PERCENT = 4;

    private final ShipmentDao shipments;
    private final OrderDao orders;
    private final TrafficEventLog feed;

    DeliverGenerator(ShipmentDao shipments, OrderDao orders, TrafficEventLog feed) {
        this.shipments = shipments;
        this.orders = orders;
        this.feed = feed;
    }

    @Override
    public int weight() {
        return 5;
    }

    @Override
    public boolean applicable(StoreSnapshot s, int maxOrders) {
        return !s.shipmentsIn(ShipmentStatus.IN_TRANSIT).isEmpty();
    }

    @Override
    public void generate(StoreSnapshot s, RandomGenerator random) {
        Shipment sh = pick(s.shipmentsIn(ShipmentStatus.IN_TRANSIT), random);
        Long orderId = sh.getOrderId();
        if (random.nextInt(100) < LOST_PERCENT) {
            shipments.scan(sh, ShipmentStatus.LOST, null, null, null, ACTOR);
            feed.publish(StoreEventType.SHIPMENT_LOST, s.ownerOf(orderId), orderId,
                    "Carrier lost #" + orderId + " after " + sh.getLastScanLocation());
            return;
        }
        int p = random.nextInt(10);
        ProofOfDelivery proof = p < 6 ? ProofOfDelivery.PHOTO : p < 8 ? ProofOfDelivery.SIGNATURE : ProofOfDelivery.NONE;
        String location = ShipmentDao.CUSTOMER_ADDRESS + (proof == ProofOfDelivery.NONE ? "" : " (" + proof.name().toLowerCase() + ")");
        shipments.scan(sh, ShipmentStatus.DELIVERED, proof, Instant.now(), location, ACTOR);
        orders.updateStatus(s.order(orderId), OrderStatus.DELIVERED, ACTOR);
        feed.publish(StoreEventType.DELIVERED, s.ownerOf(orderId), orderId, "#" + orderId + " delivered (proof: " + proof + "); trust +2");
    }
}
