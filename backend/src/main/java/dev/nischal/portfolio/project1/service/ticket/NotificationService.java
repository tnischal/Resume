package dev.nischal.portfolio.project1.service.ticket;

import dev.nischal.portfolio.project1.entity.Notification;
import dev.nischal.portfolio.project1.entity.enums.Audience;
import dev.nischal.portfolio.project1.entity.enums.Priority;

import java.util.List;

/**
 * Notifies a team. In production the channel is Slack / PagerDuty / email via SNS;
 * here notifications are stored and shown in the playground views.
 */
public interface NotificationService {

    Notification notify(Audience audience, String channel, String title, String body, Long ticketId, Priority priority);

    List<Notification> latest();
}
