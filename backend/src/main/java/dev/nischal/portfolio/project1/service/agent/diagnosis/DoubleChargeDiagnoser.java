package dev.nischal.portfolio.project1.service.agent.diagnosis;

import dev.nischal.portfolio.project1.entity.Payment;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

import static dev.nischal.portfolio.common.util.Money.format;
import static dev.nischal.portfolio.project1.service.agent.diagnosis.AgentReplies.SLA;
import static dev.nischal.portfolio.project1.service.agent.diagnosis.AgentReplies.orderRef;

/** "I was charged twice." Two captures for one order is an idempotency bug, not the customer's problem. */
@Component
public class DoubleChargeDiagnoser implements IntentDiagnoser {

    @Override
    public boolean supports(String intent) {
        return "DOUBLE_CHARGE".equals(intent);
    }

    @Override
    public Outcome diagnose(AgentContext ctx) {
        String oid = orderRef(ctx.getOrder().getId());
        List<Payment> captured = ctx.getPayments().stream().filter(p -> p.getStatus() == PaymentStatus.CAPTURED).toList();
        if (captured.size() <= 1) {
            return Outcome.of("INFORM", "Only one capture found", "No duplicate capture; likely a pending authorization",
                    "I only see one charge for order" + oid + ". A second line on your statement is usually a temporary authorization hold, which drops off within 3 to 5 business days.");
        }
        Payment duplicate = captured.get(1);
        Outcome o = Outcome.of("ENGINEERING_BUG", captured.size() + " captures for one order -> idempotency defect (POL-BIL-01)",
                        "Duplicate capture: payments " + captured.stream().map(p -> String.valueOf(p.getId())).collect(Collectors.joining(" & ")) + " for the same order",
                        "You're right, and I'm sorry about that. I can see two identical charges of $" + format(duplicate.getAmount()) + " for order" + oid
                                + ". I've flagged the duplicate for a full reversal and notified our billing engineers so it doesn't happen again. You'll get a confirmation " + SLA + ".")
                .escalate(TicketQueue.ENGINEERING, Priority.CRITICAL, "REVERSE_DUPLICATE");
        o.setAmount(duplicate.getAmount());
        o.setDuplicatePaymentId(duplicate.getId());
        o.setAlsoHelpDesk(true);
        return o;
    }
}
