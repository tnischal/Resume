package dev.nischal.portfolio.supportagent.ticketing;

import dev.nischal.portfolio.supportagent.domain.*;
import dev.nischal.portfolio.supportagent.domain.Enums.*;
import dev.nischal.portfolio.supportagent.sandbox.DataService;
import dev.nischal.portfolio.supportagent.trace.AuditService;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import dev.nischal.portfolio.supportagent.trace.DbChange;
import dev.nischal.portfolio.supportagent.trust.TrustService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Human-in-the-loop actions. A person approves, edits or rejects what the AI suggested;
 * approving executes the suggested action and posts the reply into the customer's chat.
 */
@Service
public class HelpDeskService {

    public record HitlResult(Ticket ticket, List<String> actions, List<DbChange> dbChanges) { }

    private final TicketRepository ticketsRepo;
    private final TicketService tickets;
    private final DataService data;
    private final TrustService trust;
    private final CustomerRepository customers;
    private final ShipmentRepository shipments;
    private final ChatMessageRepository chat;
    private final NotificationService notifications;
    private final AuditService audit;
    private final ChangeTracker tracker;

    public HelpDeskService(TicketRepository ticketsRepo, TicketService tickets, DataService data, TrustService trust,
                           CustomerRepository customers, ShipmentRepository shipments, ChatMessageRepository chat,
                           NotificationService notifications, AuditService audit, ChangeTracker tracker) {
        this.ticketsRepo = ticketsRepo;
        this.tickets = tickets;
        this.data = data;
        this.trust = trust;
        this.customers = customers;
        this.shipments = shipments;
        this.chat = chat;
        this.notifications = notifications;
        this.audit = audit;
        this.tracker = tracker;
    }

    public HitlResult approve(Long ticketId, String reply, String actor) {
        tracker.start();
        Ticket t = ticket(ticketId);
        List<String> actions = new ArrayList<>();
        String action = t.getSuggestedAction() == null ? "NONE" : t.getSuggestedAction();
        Customer c = data.customer(t.getCustomerId());

        switch (action) {
            case "APPROVE_REFUND" -> {
                if (t.getOrderId() != null && t.getAmount() != null) {
                    data.approveRefund(t.getOrderId(), t.getAmount(), "Approved by " + actor + " (T-" + t.getId() + ")", actor);
                    actions.add("Refund $" + t.getAmount() + " approved on order #" + t.getOrderId());
                }
            }
            case "RESHIP" -> {
                shipments.findByOrderIdOrderByIdAsc(t.getOrderId()).stream().findFirst().ifPresent(s ->
                        data.updateShipment(s.getId(), ShipmentStatus.LOST, null, null, actor));
                audit.log(t.getConversationId(), actor, "RESHIP", "replacement shipped for order #" + t.getOrderId());
                actions.add("Original shipment marked LOST; replacement shipped");
            }
            case "REVERSE_DUPLICATE" -> {
                if (t.getPaymentId() != null) {
                    data.updatePayment(t.getPaymentId(), PaymentStatus.REFUNDED, actor);
                    actions.add("Duplicate payment " + t.getPaymentId() + " reversed");
                }
            }
            case "RETRY_REFUND", "CHECK_REFUND" -> {
                if (t.getRefundId() != null) {
                    data.updateRefund(t.getRefundId(), RefundStatus.PROCESSING, null, actor);
                    actions.add("Refund " + t.getRefundId() + " retried -> PROCESSING");
                }
            }
            case "SCAN_RETURN_AND_RELEASE_REFUND" -> {
                shipments.findByOrderIdOrderByIdAsc(t.getOrderId()).stream().findFirst().ifPresent(s ->
                        data.updateShipment(s.getId(), ShipmentStatus.RETURN_RECEIVED, null, 0, actor));
                if (t.getRefundId() != null) data.updateRefund(t.getRefundId(), RefundStatus.APPROVED, null, actor);
                data.updateOrderStatus(t.getOrderId(), OrderStatus.RETURNED, actor);
                actions.add("Return scanned, refund released, order marked RETURNED (trust hook fired)");
            }
            case "RECONCILE_STATUS" -> {
                shipments.findByOrderIdOrderByIdAsc(t.getOrderId()).stream().findFirst().ifPresent(s -> {
                    OrderStatus target = s.getStatus() == ShipmentStatus.DELIVERED ? OrderStatus.DELIVERED : OrderStatus.SHIPPED;
                    data.updateOrderStatus(t.getOrderId(), target, actor);
                    actions.add("Order status reconciled to " + target);
                });
            }
            case "DENY_AND_FLAG", "FLAG_ACCOUNT", "REVIEW_ACCOUNT" -> {
                trust.apply(c, TrustService.FALSE_CLAIM, "Refund claim confirmed false by Fraud team (T-" + t.getId() + ")", actor);
                setFlag(c, true);
                actions.add("Fraud confirmed: trust " + TrustService.FALSE_CLAIM + ", account stays flagged");
            }
            default -> actions.add("No system action needed");
        }

        tickets.close(t, TicketStatus.APPROVED, "Approved by " + actor);
        postAgentReply(t, reply);
        actions.add("Reply posted to customer chat");
        audit.log(t.getConversationId(), actor, "TICKET_APPROVED", "T-" + t.getId() + " " + action);
        return new HitlResult(t, actions, tracker.drain());
    }

    /**
     * "Continue chatting": the Help Desk person replies to the customer and keeps the ticket open.
     * No money moves and nothing is decided; the AI stops answering this conversation until the
     * ticket is accepted or rejected.
     */
    public HitlResult message(Long ticketId, String reply, String actor) {
        if (reply == null || reply.isBlank()) throw new IllegalArgumentException("Message is empty");
        tracker.start();
        Ticket t = ticket(ticketId);
        if (t.getConversationId() == null) throw new IllegalStateException("Ticket T-" + ticketId + " has no conversation to reply to");
        List<String> actions = new ArrayList<>();
        if (!t.isLiveChat()) actions.add("Help desk joined the chat; AI paused for this conversation");
        tickets.markLiveChat(t);
        postAgentReply(t, reply.strip());
        actions.add("Message posted to customer chat; ticket stays OPEN");
        audit.log(t.getConversationId(), actor, "HELP_DESK_MESSAGE", "T-" + t.getId());
        return new HitlResult(t, actions, tracker.drain());
    }

    public HitlResult reject(Long ticketId, String reply, String note, String actor) {
        tracker.start();
        Ticket t = ticket(ticketId);
        List<String> actions = new ArrayList<>();
        if (t.getQueue() == TicketQueue.FRAUD) {
            setFlag(data.customer(t.getCustomerId()), false);
            actions.add("Fraud suspicion cleared; account unflagged");
            notifications.notify(Audience.HELP_DESK, "help-desk queue", "Fraud cleared for T-" + t.getId(),
                    "Fraud team cleared the customer. Handle as a normal request.", t.getId(), Priority.MEDIUM);
        }
        tickets.close(t, TicketStatus.REJECTED, note == null || note.isBlank() ? "Rejected by " + actor : note);
        if (reply != null && !reply.isBlank()) {
            postAgentReply(t, reply);
            actions.add("Reply posted to customer chat");
        }
        audit.log(t.getConversationId(), actor, "TICKET_REJECTED", "T-" + t.getId());
        return new HitlResult(t, actions, tracker.drain());
    }

    private void setFlag(Customer c, boolean flagged) {
        if (c.isFlagged() == flagged) return;
        Map<String, Object> before = tracker.snapshot(c);
        c.setFlagged(flagged);
        customers.save(c);
        tracker.updated("customers", c.getId(), before, c);
    }

    private void postAgentReply(Ticket t, String reply) {
        if (t.getConversationId() == null || reply == null || reply.isBlank()) return;
        ChatMessage m = new ChatMessage();
        m.setConversationId(t.getConversationId());
        m.setCustomerId(t.getCustomerId());
        m.setRole(ChatRole.AGENT);
        m.setText(reply);
        m.setCreatedAt(Instant.now());
        chat.save(m);
        tracker.inserted("chat_messages", m.getId(), m);
    }

    private Ticket ticket(Long id) {
        Ticket t = ticketsRepo.findById(id).orElseThrow(() -> new NoSuchElementException("ticket " + id));
        if (t.getStatus() != TicketStatus.OPEN) throw new IllegalStateException("Ticket T-" + id + " is already " + t.getStatus());
        return t;
    }
}
