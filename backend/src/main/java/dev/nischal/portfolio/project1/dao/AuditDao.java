package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.project1.entity.AuditLog;
import dev.nischal.portfolio.project1.repo.AuditLogRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Append-only audit trail: who did what, on which conversation. */
@Repository
public class AuditDao extends TrackedDao<AuditLog, AuditLogRepository> {

    public AuditDao(AuditLogRepository repository, ChangeTracker tracker) {
        super(repository, tracker, "audit_log", "audit entry");
    }

    public void log(String conversationId, String actor, String action, String details) {
        AuditLog a = new AuditLog();
        a.setConversationId(conversationId);
        a.setActor(actor);
        a.setAction(action);
        a.setDetails(details);
        insert(a);
    }

    /** System-level change that is not tied to a chat conversation. */
    public void log(String actor, String action, String details) {
        log(null, actor, action, details);
    }

    public List<AuditLog> latest() {
        return repository.findTop100ByOrderByIdDesc();
    }
}
