package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/** Spring Data access to the Payment table. Writes go through the matching DAO so they are tracked and audited. */
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByOrderIdOrderByIdAsc(Long orderId);

    List<Payment> findByOrderIdIn(Collection<Long> orderIds);
}
