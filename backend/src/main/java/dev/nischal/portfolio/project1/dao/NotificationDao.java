package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.project1.entity.Notification;
import dev.nischal.portfolio.project1.entity.enums.Audience;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.repo.NotificationRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class NotificationDao extends TrackedDao<Notification, NotificationRepository> {

    public NotificationDao(NotificationRepository repository, ChangeTracker tracker) {
        super(repository, tracker, "notifications", "notification");
    }

    public Notification create(Audience audience, String channel, String title, String body, Long ticketId, Priority priority) {
        Notification n = new Notification();
        n.setAudience(audience);
        n.setChannel(channel);
        n.setTitle(title);
        n.setBody(body);
        n.setTicketId(ticketId);
        n.setPriority(priority);
        return insert(n);
    }

    public List<Notification> latest() {
        return repository.findTop50ByOrderByIdDesc();
    }
}
