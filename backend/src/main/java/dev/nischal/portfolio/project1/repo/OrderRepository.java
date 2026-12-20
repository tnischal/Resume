package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

/** Spring Data access to the CustomerOrder table. Writes go through the matching DAO so they are tracked and audited. */
public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<CustomerOrder> findByCustomerIdIn(Collection<Long> customerIds);

    long countByCustomerId(Long customerId);

    /** Order numbers are business keys; new ones continue after the highest existing number. */
    @Query("select coalesce(max(o.id), 1000) from CustomerOrder o")
    Long maxId();
}
