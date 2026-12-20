package dev.nischal.portfolio.supportagent.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "tickets")
@Getter @Setter @NoArgsConstructor
public class Ticket {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long customerId;
    private Long orderId;
    private String conversationId;
    @Enumerated(EnumType.STRING)
    private Enums.TicketQueue queue;
    @Enumerated(EnumType.STRING)
    private Enums.Priority priority;
    @Enumerated(EnumType.STRING)
    private Enums.TicketStatus status = Enums.TicketStatus.OPEN;
    private String intent;
    @Column(length = 1000)
    private String summary;
    @Column(length = 1000)
    private String rootCause;
    @Column(length = 2000)
    private String suggestedReply;
    /** Machine-readable action Help Desk can approve, e.g. APPROVE_REFUND, RESHIP, NONE. */
    private String suggestedAction;
    private BigDecimal amount;
    /** Target rows for the suggested action, so Help Desk approval can execute it. */
    private Long refundId;
    private Long paymentId;
    private Integer riskScore;
    private Integer trustScore;
    @Column(length = 2000)
    private String riskBreakdown;
    @Column(length = 2000)
    private String resolutionNote;
    /** True once a Help Desk person has started chatting with the customer; the AI then stays quiet. */
    private boolean liveChat;
    private Instant createdAt;
    private Instant resolvedAt;
}
