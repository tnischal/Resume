package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.project1.dao.AuditDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Component
public class ReshipAction implements TicketAction {

    private final ShipmentDao shipments;
    private final AuditDao audit;

    public ReshipAction(ShipmentDao shipments, AuditDao audit) {
        this.shipments = shipments;
        this.audit = audit;
    }

    @Override
    public Set<String> codes() {
        return Set.of("RESHIP");
    }

    @Override
    public List<String> execute(Ticket t, String actor) {
        shipments.firstFor(t.getOrderId()).ifPresent(s -> shipments.scan(s, ShipmentStatus.LOST, null, null, null, actor));
        audit.log(t.getConversationId(), actor, "RESHIP", "replacement shipped for order #" + t.getOrderId());
        return List.of("Original shipment marked LOST; replacement shipped");
    }

    @Override
    public String customerReply(BigDecimal amount) {
        return "Thanks for waiting. The carrier couldn't locate your package, so we've shipped a replacement at no cost. You'll get new tracking by email shortly.";
    }
}
