package dev.nischal.portfolio.supportagent.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findAllByOrderByIdDesc();
    List<Ticket> findByQueueOrderByIdDesc(Enums.TicketQueue queue);
    List<Ticket> findByCustomerIdOrderByIdDesc(Long customerId);
}
