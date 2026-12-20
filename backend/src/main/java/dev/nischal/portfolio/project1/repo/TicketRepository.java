package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.entity.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Spring Data access to the Ticket table. Writes go through the matching DAO so they are tracked and audited. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findAllByOrderByIdDesc();

    List<Ticket> findByQueueOrderByIdDesc(TicketQueue queue);

    List<Ticket> findByCustomerIdOrderByIdDesc(Long customerId);

    Optional<Ticket> findFirstByConversationIdAndStatusAndLiveChatTrueOrderByIdDesc(String conversationId, TicketStatus status);
}
