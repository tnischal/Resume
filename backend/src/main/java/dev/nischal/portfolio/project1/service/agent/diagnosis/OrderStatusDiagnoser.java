package dev.nischal.portfolio.project1.service.agent.diagnosis;

import dev.nischal.portfolio.common.util.Text;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.entity.enums.ProofOfDelivery;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import org.springframework.stereotype.Component;

import static dev.nischal.portfolio.common.util.Dates.day;
import static dev.nischal.portfolio.common.util.Dates.daysSince;
import static dev.nischal.portfolio.project1.service.agent.diagnosis.AgentReplies.SLA;
import static dev.nischal.portfolio.project1.service.agent.diagnosis.AgentReplies.orderRef;

/** "Where is my order?" Reads the carrier data and spots stalled parcels or services that disagree. */
@Component
public class OrderStatusDiagnoser implements IntentDiagnoser {

    private static final int STALLED_SCAN_DAYS = 4;
    private static final int MISMATCH_GRACE_DAYS = 2;

    @Override
    public boolean supports(String intent) {
        return "ORDER_STATUS".equals(intent);
    }

    @Override
    public Outcome diagnose(AgentContext ctx) {
        CustomerOrder order = ctx.getOrder();
        Shipment ship = ctx.firstShipment();
        String oid = orderRef(order.getId());
        if (ship == null) {
            return Outcome.of("INFORM", "No shipment yet", "Order not shipped",
                    "Order" + oid + " hasn't shipped yet. You'll get a tracking link by email as soon as it does.");
        }
        if (statusMismatch(order, ship)) {
            return Outcome.of("ENGINEERING_BUG", "Order service and shipment service disagree -> data inconsistency",
                            "Status mismatch: order=" + order.getStatus() + ", shipment=" + ship.getStatus() + " (event not consumed?)",
                            "Our systems are showing conflicting delivery statuses for order" + oid + ", so I've asked our engineering team to check it. "
                                    + "The carrier's latest update is: " + Text.humanize(ship.getStatus().name()) + ". We'll follow up " + SLA + ".")
                    .escalate(TicketQueue.ENGINEERING, Priority.HIGH, "RECONCILE_STATUS");
        }
        if (stalled(ship)) {
            return Outcome.of("ESCALATE_HELP_DESK", "No carrier scan for > 4 days (POL-SHP-01)",
                            "Package stalled: last scan " + ship.getLastScanLocation() + " on " + day(ship.getLastScanAt()),
                            "Your package for order" + oid + " was last scanned in " + ship.getLastScanLocation() + " on " + day(ship.getLastScanAt())
                                    + ", which is longer than it should be. I've opened a trace with the carrier and asked a specialist to arrange a replacement if it doesn't move. You'll hear back " + SLA + ".")
                    .escalate(TicketQueue.HELP_DESK, Priority.HIGH, "RESHIP");
        }
        if (ship.getStatus() == ShipmentStatus.DELIVERED) {
            return Outcome.of("INFORM", "Delivered", "Carrier confirms delivery",
                    "Order" + oid + " (" + order.getItem() + ") was delivered on " + day(ship.getLastScanAt())
                            + (ship.getProofOfDelivery() != ProofOfDelivery.NONE
                            ? ", and the carrier recorded a " + ship.getProofOfDelivery().name().toLowerCase() + " as proof of delivery." : "."));
        }
        return Outcome.of("INFORM", "In transit normally", "On schedule",
                "Order" + oid + " is " + Text.humanize(ship.getStatus().name()) + " with " + ship.getCarrier()
                        + " (tracking " + ship.getTrackingNo() + "). Last scan: " + ship.getLastScanLocation() + " on " + day(ship.getLastScanAt()) + ".");
    }

    private static boolean statusMismatch(CustomerOrder order, Shipment ship) {
        return order.getStatus() == OrderStatus.DELIVERED && ship.getStatus() != ShipmentStatus.DELIVERED
                || order.getStatus() == OrderStatus.SHIPPED && ship.getStatus() == ShipmentStatus.DELIVERED
                && daysSince(ship.getLastScanAt()) > MISMATCH_GRACE_DAYS;
    }

    private static boolean stalled(Shipment ship) {
        return ship.getStatus() == ShipmentStatus.IN_TRANSIT && daysSince(ship.getLastScanAt()) > STALLED_SCAN_DAYS
                || ship.getStatus() == ShipmentStatus.LOST;
    }
}
