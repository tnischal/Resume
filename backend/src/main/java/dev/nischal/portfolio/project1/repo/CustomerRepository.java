package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Spring Data access to the Customer table. Writes go through the matching DAO so they are tracked and audited. */
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findAllByOrderByIdAsc();

    List<Customer> findByFlaggedTrue();

    List<Customer> findByPersona(String persona);
}
