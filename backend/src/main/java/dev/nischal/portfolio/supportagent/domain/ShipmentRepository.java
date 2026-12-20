package dev.nischal.portfolio.supportagent.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    List<Shipment> findByOrderIdOrderByIdAsc(Long orderId);
}
