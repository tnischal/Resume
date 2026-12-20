package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.TrustEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Spring Data access to the TrustEvent table. Writes go through the matching DAO so they are tracked and audited. */
public interface TrustEventRepository extends JpaRepository<TrustEvent, Long> {
    List<TrustEvent> findByCustomerIdOrderByIdAsc(Long customerId);
}
