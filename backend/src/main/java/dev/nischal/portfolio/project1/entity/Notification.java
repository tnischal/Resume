package dev.nischal.portfolio.project1.entity;

import dev.nischal.portfolio.project1.entity.enums.Audience;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notifications")
@Getter @Setter @NoArgsConstructor
public class Notification extends TimestampedEntity {
    @Enumerated(EnumType.STRING)
    private Audience audience;
    private String channel;
    private String title;
    @Column(length = 2000)
    private String body;
    private Long ticketId;
    @Enumerated(EnumType.STRING)
    private Priority priority;
}
