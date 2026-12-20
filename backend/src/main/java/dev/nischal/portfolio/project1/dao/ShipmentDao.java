package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.common.util.Text;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.repo.ShipmentRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class ShipmentDao extends TrackedDao<Shipment, ShipmentRepository> {

    public static final String DEFAULT_CARRIER = "UPS";
    public static final String HUB = "Dallas, TX hub";
    public static final String CUSTOMER_ADDRESS = "Customer address";

    private final AuditDao audit;

    public ShipmentDao(ShipmentRepository repository, ChangeTracker tracker, AuditDao audit) {
        super(repository, tracker, "shipments", "shipment");
        this.audit = audit;
    }

    public Shipment create(Long orderId, ShipmentStatus status, ProofOfDelivery proof, String carrier,
                           Instant lastScanAt, String location, String actor) {
        Shipment s = new Shipment();
        s.setOrderId(orderId);
        s.setCarrier(Text.isBlank(carrier) ? DEFAULT_CARRIER : carrier);
        s.setTrackingNo("1Z" + (100000 + orderId * 7));
        s.setStatus(status);
        s.setProofOfDelivery(proof == null ? ProofOfDelivery.NONE : proof);
        s.setLastScanAt(lastScanAt == null ? Instant.now() : lastScanAt);
        s.setLastScanLocation(location != null ? location : status == ShipmentStatus.DELIVERED ? CUSTOMER_ADDRESS : HUB);
        insert(s);
        audit.log(actor, "SHIPMENT_CREATED", "shipment for #" + orderId + " " + status);
        return s;
    }

    /**
     * A carrier scan or a manual correction. Null arguments leave that column unchanged.
     */
    public Shipment scan(Shipment s, ShipmentStatus status, ProofOfDelivery proof, Instant scanAt, String location, String actor) {
        update(s, x -> {
            if (status != null) x.setStatus(status);
            if (proof != null) x.setProofOfDelivery(proof);
            if (scanAt != null) x.setLastScanAt(scanAt);
            if (location != null) x.setLastScanLocation(location);
        });
        audit.log(actor, "SHIPMENT_STATUS", "shipment " + s.getId() + " -> " + s.getStatus()
                + (location == null ? "" : " @ " + location));
        return s;
    }

    public List<Shipment> byOrder(Long orderId) {
        return repository.findByOrderIdOrderByIdAsc(orderId);
    }

    public Optional<Shipment> firstFor(Long orderId) {
        return byOrder(orderId).stream().findFirst();
    }

    public List<Shipment> byOrders(Collection<Long> orderIds) {
        return orderIds.isEmpty() ? List.of() : repository.findByOrderIdIn(orderIds);
    }
}
