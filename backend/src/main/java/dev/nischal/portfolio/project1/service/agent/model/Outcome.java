package dev.nischal.portfolio.project1.service.agent.model;

import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.risk.RiskAssessment;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The agent's verdict on one message: what was decided, why, where it is routed,
 * what should happen, and a template reply. Built by the risk assessor or a diagnoser.
 */
@Getter @Setter
public class Outcome {
    private String decision;
    private String rule;
    private String rootCause;
    private String draft;
    private TicketQueue queue;
    private Priority priority = Priority.MEDIUM;
    private String suggestedAction;
    private BigDecimal amount;
    private Long refundId;
    private Long duplicatePaymentId;
    /** Refund immediately (low risk, within the auto-approve limit). */
    private boolean autoRefund;
    /** Reply must stay close to the template (low trust, fraud, injection). */
    private boolean templateOnly;
    /** Also open a Help Desk ticket next to the main one (e.g. approve a duplicate-charge reversal). */
    private boolean alsoHelpDesk;
    private RiskAssessment risk;
    private final Map<String, Object> facts = new LinkedHashMap<>();

    public static Outcome of(String decision, String rule, String rootCause, String draft) {
        Outcome o = new Outcome();
        o.decision = decision;
        o.rule = rule;
        o.rootCause = rootCause;
        o.draft = draft;
        return o;
    }

    /** Hands the case to a team. */
    public Outcome escalate(TicketQueue queue, Priority priority, String suggestedAction) {
        this.queue = queue;
        this.priority = priority;
        this.suggestedAction = suggestedAction;
        return this;
    }

    public boolean isEscalated() {
        return queue != null;
    }

    public boolean isDenial() {
        return decision != null && decision.startsWith("DENY");
    }

    public void appendToDraft(String text) {
        draft = draft + text;
    }
}
