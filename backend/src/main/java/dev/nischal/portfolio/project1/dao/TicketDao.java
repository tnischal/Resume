package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.entity.enums.TicketStatus;
import dev.nischal.portfolio.project1.repo.TicketRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class TicketDao extends TrackedDao<Ticket, TicketRepository> {

    public TicketDao(TicketRepository repository, ChangeTracker tracker) {
        super(repository, tracker, "tickets", "ticket");
    }

    public Ticket open(Ticket t) {
        t.setStatus(TicketStatus.OPEN);
        return insert(t);
    }

    public Ticket close(Ticket t, TicketStatus status, String note) {
        return update(t, x -> {
            x.setStatus(status);
            x.setResolutionNote(note);
            x.setResolvedAt(Instant.now());
        });
    }

    public Ticket markLiveChat(Ticket t) {
        return t.isLiveChat() ? t : update(t, x -> x.setLiveChat(true));
    }

    /** The open ticket on this conversation that a Help Desk person is chatting on, if any. */
    public Optional<Ticket> liveChatOn(String conversationId) {
        if (conversationId == null) return Optional.empty();
        return repository.findFirstByConversationIdAndStatusAndLiveChatTrueOrderByIdDesc(conversationId, TicketStatus.OPEN);
    }

    public List<Ticket> latestFirst(TicketQueue queue) {
        return queue == null ? repository.findAllByOrderByIdDesc() : repository.findByQueueOrderByIdDesc(queue);
    }

    public List<Ticket> byCustomer(Long customerId) {
        return repository.findByCustomerIdOrderByIdDesc(customerId);
    }

    public List<Ticket> all() {
        return repository.findAll();
    }
}
