package dev.nischal.portfolio.supportagent.ticketing;

import dev.nischal.portfolio.supportagent.domain.Enums;
import dev.nischal.portfolio.supportagent.domain.Notification;
import dev.nischal.portfolio.supportagent.domain.NotificationRepository;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Stores notifications for each audience. In production the channel would be
 * Slack / PagerDuty / email via SNS; here they appear in the playground views.
 */
@Service
public class NotificationService {
    private final NotificationRepository repo;
    private final ChangeTracker tracker;

    public NotificationService(NotificationRepository repo, ChangeTracker tracker) {
        this.repo = repo;
        this.tracker = tracker;
    }

    public Notification notify(Enums.Audience audience, String channel, String title, String body,
                               Long ticketId, Enums.Priority priority) {
        Notification n = new Notification();
        n.setAudience(audience);
        n.setChannel(channel);
        n.setTitle(title);
        n.setBody(body);
        n.setTicketId(ticketId);
        n.setPriority(priority);
        n.setCreatedAt(Instant.now());
        repo.save(n);
        tracker.inserted("notifications", n.getId(), n);
        return n;
    }
}
