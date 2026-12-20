package dev.nischal.portfolio.supportagent.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findAllByOrderByIdDesc();
    List<Ticket> findByQueueOrderByIdDesc(Enums.TicketQueue queue);
    List<Ticket> findByCustomerIdOrderByIdDesc(Long customerId);
    Optional<Ticket> findFirstByConversationIdAndStatusAndLiveChatTrueOrderByIdDesc(String conversationId, Enums.TicketStatus status);
}
