package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Shipment;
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

/** The carrier scans a labelled parcel at a hub. */
@Component
class TransitGenerator implements TrafficEventGenerator {

    private final ShipmentDao shipments;
    private final TrafficEventLog feed;

    TransitGenerator(ShipmentDao shipments, TrafficEventLog feed) {
        this.shipments = shipments;
        this.feed = feed;
    }

    @Override
    public int weight() {
        return 4;
    }

    @Override
    public boolean applicable(StoreSnapshot s, int maxOrders) {
        return !s.shipmentsIn(ShipmentStatus.LABEL_CREATED).isEmpty();
    }

    @Override
    public void generate(StoreSnapshot s, RandomGenerator random) {
        Shipment sh = pick(s.shipmentsIn(ShipmentStatus.LABEL_CREATED), random);
        String hub = pick(StoreCatalog.HUBS, random);
        shipments.scan(sh, ShipmentStatus.IN_TRANSIT, null, Instant.now(), hub, ACTOR);
        feed.publish(StoreEventType.IN_TRANSIT, s.ownerOf(sh.getOrderId()), sh.getOrderId(),
                sh.getCarrier() + " scanned #" + sh.getOrderId() + " at " + hub);
    }
}
