package dev.nischal.portfolio.supportagent.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "notifications")
@Getter @Setter @NoArgsConstructor
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    private Enums.Audience audience;
    private String channel;
    private String title;
    @Column(length = 2000)
    private String body;
    private Long ticketId;
    @Enumerated(EnumType.STRING)
    private Enums.Priority priority;
    private Instant createdAt;
}
