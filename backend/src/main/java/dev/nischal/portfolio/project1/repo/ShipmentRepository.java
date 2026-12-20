package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/** Spring Data access to the Shipment table. Writes go through the matching DAO so they are tracked and audited. */
public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    List<Shipment> findByOrderIdOrderByIdAsc(Long orderId);

    List<Shipment> findByOrderIdIn(Collection<Long> orderIds);
}
