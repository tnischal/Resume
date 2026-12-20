package dev.nischal.portfolio.project1.service.ticket.impl;

import dev.nischal.portfolio.project1.dao.NotificationDao;
import dev.nischal.portfolio.project1.entity.Notification;
import dev.nischal.portfolio.project1.entity.enums.Audience;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.service.ticket.NotificationService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationDao notifications;

    public NotificationServiceImpl(NotificationDao notifications) {
        this.notifications = notifications;
    }

    @Override
    public Notification notify(Audience audience, String channel, String title, String body, Long ticketId, Priority priority) {
        return notifications.create(audience, channel, title, body, ticketId, priority);
    }

    @Override
    public List<Notification> latest() {
        return notifications.latest();
    }
}
