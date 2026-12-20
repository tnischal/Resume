package dev.nischal.portfolio.project1.service.agent.diagnosis;

import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import org.springframework.stereotype.Component;

import java.util.List;

import static dev.nischal.portfolio.common.util.Dates.day;
import static dev.nischal.portfolio.common.util.Dates.daysSince;
import static dev.nischal.portfolio.common.util.Money.format;
import static dev.nischal.portfolio.project1.service.agent.diagnosis.AgentReplies.SLA;
import static dev.nischal.portfolio.project1.service.agent.diagnosis.AgentReplies.orderRef;

/** "Where is my refund?" Explains the refund's state and escalates when it is stuck. */
@Component
public class RefundStatusDiagnoser implements IntentDiagnoser {

    private static final int WAREHOUSE_SCAN_DAYS = 4;
    private static final int STALE_REFUND_DAYS = 5;

    @Override
    public boolean supports(String intent) {
        return "REFUND_STATUS".equals(intent);
    }

    @Override
    public Outcome diagnose(AgentContext ctx) {
        String oid = orderRef(ctx.getOrder().getId());
        List<Refund> refs = ctx.getRefunds();
        Refund r = refs.isEmpty() ? null : refs.get(refs.size() - 1);
        Shipment ship = ctx.firstShipment();
        if (r == null) {
            return Outcome.of("INFORM", "No refund on file", "Customer asked about a refund that was never requested",
                    "I don't see a refund request on order" + oid + " yet. If you'd like one, tell me what went wrong and I'll start it for you.");
        }
        if (r.getStatus() == RefundStatus.FAILED || r.getErrorCode() != null) return failed(r, oid);
        if (r.getStatus() == RefundStatus.PENDING_WAREHOUSE && returnArrivedButNotScanned(ship)) return warehouse(r, ship, oid);
        return switch (r.getStatus()) {
            case PENDING_WAREHOUSE -> Outcome.of("INFORM", "Return still in transit", "Waiting for the return to reach the warehouse",
                    "Your return for order" + oid + " is still on its way to our warehouse. As soon as it's scanned in, your refund of $"
                            + format(r.getAmount()) + " is released within 5 business days.");
            case COMPLETED -> Outcome.of("INFORM", "Refund completed", "Refund already paid out",
                    "Your refund of $" + format(r.getAmount()) + " for order" + oid + " was completed on " + day(r.getUpdatedAt())
                            + ". Depending on your bank it can take a few days to show.");
            case DENIED -> {
                Outcome o = Outcome.of("INFORM", "Refund denied previously", "Refund was reviewed and denied",
                        "The refund request for order" + oid + " was reviewed and couldn't be approved. If you have new information, I can pass it to a specialist.");
                o.setTemplateOnly(true);
                yield o;
            }
            default -> inProgress(r, oid);
        };
    }

    private static boolean returnArrivedButNotScanned(Shipment ship) {
        return ship != null && (ship.getStatus() == ShipmentStatus.RETURN_RECEIVED
                || ship.getStatus() == ShipmentStatus.RETURN_IN_TRANSIT && daysSince(ship.getLastScanAt()) > WAREHOUSE_SCAN_DAYS);
    }

    private static Outcome failed(Refund r, String oid) {
        Outcome o = Outcome.of("ENGINEERING_BUG", "System error on refund (errorCode=" + r.getErrorCode() + ") -> software bug",
                        "Refund " + r.getId() + " failed at payment provider: " + (r.getErrorCode() == null ? "unknown error" : r.getErrorCode()),
                        "I can see your refund of $" + format(r.getAmount()) + " for order" + oid + " was approved, but our payment system hit an error while sending it. "
                                + "That's on us. I've raised it with our engineering team as a priority, and we'll confirm as soon as it goes through.")
                .escalate(TicketQueue.ENGINEERING, Priority.CRITICAL, "RETRY_REFUND");
        o.setRefundId(r.getId());
        o.setAmount(r.getAmount());
        return o;
    }

    private static Outcome warehouse(Refund r, Shipment ship, String oid) {
        Outcome o = Outcome.of("ESCALATE_WAREHOUSE",
                        "Refund waits on warehouse scan, return arrived " + daysSince(ship.getLastScanAt()) + " days ago",
                        "Return delivered to warehouse on " + day(ship.getLastScanAt()) + " but never scanned in, so the refund is not released",
                        "Your return for order" + oid + " reached our warehouse on " + day(ship.getLastScanAt())
                                + " but hasn't been scanned in yet, which is why the refund hasn't been released. I've escalated it to the warehouse team with high priority. "
                                + "Refunds are issued within 5 business days of the scan.")
                .escalate(TicketQueue.WAREHOUSE, Priority.HIGH, "SCAN_RETURN_AND_RELEASE_REFUND");
        o.setRefundId(r.getId());
        o.setAmount(r.getAmount());
        return o;
    }

    private static Outcome inProgress(Refund r, String oid) {
        boolean stale = daysSince(r.getUpdatedAt()) > STALE_REFUND_DAYS;
        if (!stale) {
            return Outcome.of("INFORM", "Refund in progress", "Refund being processed",
                    "Your refund of $" + format(r.getAmount()) + " for order" + oid
                            + " is approved and processing. It should reach your original payment method within 3 to 5 business days.");
        }
        Outcome o = Outcome.of("ESCALATE_HELP_DESK", "Refund stuck in " + r.getStatus() + " for > 5 days", "Refund stuck in " + r.getStatus(),
                        "Your refund of $" + format(r.getAmount()) + " has been processing longer than it should. I've asked a specialist to check it and they'll update you " + SLA + ".")
                .escalate(TicketQueue.HELP_DESK, Priority.MEDIUM, "CHECK_REFUND");
        o.setRefundId(r.getId());
        return o;
    }
}
