package dev.nischal.portfolio.supportagent.ticketing;

import dev.nischal.portfolio.supportagent.domain.Enums;
import dev.nischal.portfolio.supportagent.domain.Ticket;
import dev.nischal.portfolio.supportagent.domain.TicketRepository;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Service
public class TicketService {
    private final TicketRepository repo;
    private final ChangeTracker tracker;

    public TicketService(TicketRepository repo, ChangeTracker tracker) {
        this.repo = repo;
        this.tracker = tracker;
    }

    public Ticket open(Ticket t) {
        t.setStatus(Enums.TicketStatus.OPEN);
        t.setCreatedAt(Instant.now());
        repo.save(t);
        tracker.inserted("tickets", t.getId(), t);
        return t;
    }

    /** The open ticket on this conversation that a Help Desk person is chatting on, if any. */
    public Optional<Ticket> liveChat(String conversationId) {
        if (conversationId == null) return Optional.empty();
        return repo.findFirstByConversationIdAndStatusAndLiveChatTrueOrderByIdDesc(conversationId, Enums.TicketStatus.OPEN);
    }

    public Ticket markLiveChat(Ticket t) {
        if (t.isLiveChat()) return t;
        Map<String, Object> before = tracker.snapshot(t);
        t.setLiveChat(true);
        repo.save(t);
        tracker.updated("tickets", t.getId(), before, t);
        return t;
    }

    public Ticket close(Ticket t, Enums.TicketStatus status, String note) {
        Map<String, Object> before = tracker.snapshot(t);
        t.setStatus(status);
        t.setResolutionNote(note);
        t.setResolvedAt(Instant.now());
        repo.save(t);
        tracker.updated("tickets", t.getId(), before, t);
        return t;
    }
}
