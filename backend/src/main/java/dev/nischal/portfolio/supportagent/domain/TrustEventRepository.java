package dev.nischal.portfolio.supportagent.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrustEventRepository extends JpaRepository<TrustEvent, Long> {
    List<TrustEvent> findByCustomerIdOrderByIdAsc(Long customerId);
}
