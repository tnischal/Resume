package dev.nischal.portfolio.supportagent.trace;

import dev.nischal.portfolio.supportagent.domain.AuditLog;
import dev.nischal.portfolio.supportagent.domain.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuditService {
    private final AuditLogRepository repo;
    private final ChangeTracker tracker;

    public AuditService(AuditLogRepository repo, ChangeTracker tracker) {
        this.repo = repo;
        this.tracker = tracker;
    }

    public void log(String conversationId, String actor, String action, String details) {
        AuditLog a = new AuditLog();
        a.setConversationId(conversationId);
        a.setActor(actor);
        a.setAction(action);
        a.setDetails(details);
        a.setCreatedAt(Instant.now());
        repo.save(a);
        tracker.inserted("audit_log", a.getId(), a);
    }
}
