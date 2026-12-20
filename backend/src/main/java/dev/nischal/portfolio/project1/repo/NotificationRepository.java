package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Spring Data access to the Notification table. Writes go through the matching DAO so they are tracked and audited. */
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop50ByOrderByIdDesc();
}
