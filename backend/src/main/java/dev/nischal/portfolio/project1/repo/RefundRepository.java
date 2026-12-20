package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/** Spring Data access to the Refund table. Writes go through the matching DAO so they are tracked and audited. */
public interface RefundRepository extends JpaRepository<Refund, Long> {
    List<Refund> findByOrderIdOrderByIdAsc(Long orderId);

    List<Refund> findByOrderIdIn(Collection<Long> orderIds);
}
