package dev.nischal.portfolio.project1.service.agent.diagnosis;

import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Payment;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.entity.enums.ShipmentStatus;
import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.CustomerFacts;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import dev.nischal.portfolio.project1.service.nlu.NluResult;
import dev.nischal.portfolio.project1.service.risk.RiskAssessment;
import dev.nischal.portfolio.project1.service.risk.RiskAssessment.Decision;
import dev.nischal.portfolio.project1.service.risk.RiskEngine;
import dev.nischal.portfolio.project1.service.risk.RiskInput;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import dev.nischal.portfolio.project1.service.trust.TrustTier;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

import static dev.nischal.portfolio.common.util.Money.format;
import static dev.nischal.portfolio.project1.service.agent.diagnosis.AgentReplies.SLA;
import static dev.nischal.portfolio.project1.service.agent.diagnosis.AgentReplies.orderRef;

/**
 * Money claims (refund, not received, damaged): gathers the facts, asks the deterministic
 * {@link RiskEngine} for a decision, and turns that decision into an {@link Outcome}.
 * The LLM never takes part in this.
 */
@Component
public class MoneyClaimAssessor {

    private static final BigDecimal HIGH_PRIORITY_AMOUNT = new BigDecimal("300");
    /** Grace days on top of the return window before a claim counts as late. */
    private static final long WINDOW_GRACE_DAYS = 7;

    private final RiskEngine riskEngine;
    private final RefundDao refunds;

    public MoneyClaimAssessor(RiskEngine riskEngine, RefundDao refunds) {
        this.riskEngine = riskEngine;
        this.refunds = refunds;
    }

    public Outcome assess(AgentContext ctx) {
        NluResult nlu = ctx.getNlu();
        CustomerOrder order = ctx.getOrder();
        BigDecimal paid = ctx.getPayments().stream()
                .filter(p -> p.getStatus() != PaymentStatus.FAILED && p.getStatus() != PaymentStatus.AUTHORIZED)
                .map(Payment::getAmount).findFirst().orElse(BigDecimal.ZERO);
        BigDecimal refunded = order == null ? BigDecimal.ZERO : refunds.refundedTotal(order.getId());
        BigDecimal requested = nlu.amount() != null ? nlu.amount()
                : order != null ? paid.subtract(refunded).max(BigDecimal.ZERO) : BigDecimal.ZERO;

        RiskInput in = riskInput(ctx, requested, paid, refunded);
        RiskAssessment ra = riskEngine.assess(in);
        ctx.getTrace().step("risk", "Risk score " + ra.score() + " -> " + ra.decision(), ra.explanation(), statusOf(ra.decision()),
                Map.of("engine", "RiskEngine (plain Java rules, no LLM)", "input", in, "hardChecks", ra.hardChecks(),
                        "signals", ra.signals(), "score", ra.score(), "trustTier", ra.trustTier(),
                        "autoApproveLimit", ra.autoApproveLimit(), "decision", ra.decision()));

        Outcome o = toOutcome(ra, requested, order == null ? null : order.getId());
        o.setRisk(ra);
        o.setAmount(requested);
        o.getFacts().put("claim", nlu.intent());
        o.getFacts().put("amount", "$" + format(requested));
        if (order != null) o.getFacts().put("order", "#" + order.getId() + " " + order.getItem());
        return o;
    }

    private RiskInput riskInput(AgentContext ctx, BigDecimal requested, BigDecimal paid, BigDecimal refunded) {
        NluResult nlu = ctx.getNlu();
        CustomerOrder order = ctx.getOrder();
        CustomerFacts facts = ctx.getFacts();
        Shipment ship = ctx.firstShipment();
        boolean storyChanged = false;
        if (order != null) {
            String prev = ctx.getMemory().rememberClaim(order.getId(), nlu.intent());
            storyChanged = prev != null && !prev.equals(nlu.intent())
                    && !prev.equals("REFUND_REQUEST") && !nlu.intent().equals("REFUND_REQUEST");
        }
        boolean withinWindow = order != null
                && order.getCreatedAt().plus(Duration.ofDays(order.getReturnWindowDays() + WINDOW_GRACE_DAYS)).isAfter(Instant.now());
        return new RiskInput(nlu.intent(), requested, ctx.getCustomer().getTrustScore(), facts.accountAgeDays(),
                facts.orders12m(), facts.refunded12m(), facts.claims30d(),
                nlu.orderId() == null ? order != null : ctx.isOrderFound(), ctx.isOrderBelongsToCustomer(),
                ctx.getPayments().stream().anyMatch(Payment::isSettled),
                paid, refunded, withinWindow, order != null && order.isRefundEligible(),
                ship != null && ship.getStatus() == ShipmentStatus.DELIVERED,
                ship == null ? "NONE" : ship.getProofOfDelivery().name(), nlu.photoProvided(), ctx.injectionDetected(), storyChanged);
    }

    private Outcome toOutcome(RiskAssessment ra, BigDecimal requested, Long orderId) {
        String oid = orderRef(orderId);
        return switch (ra.decision()) {
            case DENY_NO_PURCHASE -> denyNoPurchase(ra, requested);
            case DENY_INELIGIBLE -> denyIneligible(ra, oid);
            case FRAUD_REVIEW -> {
                Outcome o = Outcome.of("FRAUD_REVIEW", "Risk >= 70", "High-risk claim: " + topSignals(ra),
                        "Thanks for reaching out. Your request has been passed to our help desk team for review, "
                                + "and a specialist will respond within 3 to 5 business days.")
                        .escalate(TicketQueue.FRAUD, Priority.HIGH, "DENY_AND_FLAG");
                o.setTemplateOnly(true);
                yield o;
            }
            case HELP_DESK_REVIEW -> Outcome.of("HELP_DESK_REVIEW", ra.explanation(),
                            "Needs human review: " + (ra.signals().isEmpty() ? "above auto-approve limit" : topSignals(ra)),
                            ra.trustTier() == TrustTier.LOW
                                    ? "Your request has been submitted for review. A help desk specialist will respond within 3 to 5 business days."
                                    : "I've passed your request for order" + oid + " to our help desk team with all the details, so you "
                                    + "won't need to repeat yourself. A help desk specialist will respond " + SLA + ".")
                    .escalate(TicketQueue.HELP_DESK,
                            requested.compareTo(HIGH_PRIORITY_AMOUNT) > 0 ? Priority.HIGH : Priority.MEDIUM, "APPROVE_REFUND");
            case ASK_EVIDENCE -> Outcome.of("ASK_EVIDENCE", "Damage claim without photo", "Awaiting photo evidence",
                    "I'm sorry the item arrived damaged. To sort this out quickly, could you upload a photo of the damage and the packaging? "
                            + "Once I have it, I can usually resolve this right away.");
            case AUTO_APPROVE -> {
                Outcome o = Outcome.of("AUTO_APPROVE", ra.explanation(), "Low-risk claim within auto-approve limit",
                        "Good news: I've approved a refund of $" + format(requested) + " for order" + oid
                                + ". It will appear on your original payment method within 3 to 5 business days.");
                o.setSuggestedAction("APPROVE_REFUND");
                o.setAutoRefund(true);
                yield o;
            }
        };
    }

    private Outcome denyNoPurchase(RiskAssessment ra, BigDecimal requested) {
        Outcome o = Outcome.of("DENY_NO_PURCHASE", "Hard check failed: no matching purchase",
                "No purchase on this account matches the request",
                "I couldn't find a purchase on your account that matches this request. If you ordered with a different email "
                        + "address, please share the order number and I'll take another look.");
        o.setTemplateOnly(true);
        if (ra.fraudSignal()) {
            o.escalate(TicketQueue.FRAUD, Priority.HIGH, "FLAG_ACCOUNT");
            o.setRootCause("Refund of $" + format(requested) + " requested with no purchase history");
        }
        return o;
    }

    private Outcome denyIneligible(RiskAssessment ra, String oid) {
        String failed = ra.hardChecks().stream().filter(c -> !c.passed()).map(RiskAssessment.Check::name).findFirst().orElse("eligibility");
        String rootCause = ra.hardChecks().stream().filter(c -> !c.passed())
                .map(c -> c.name() + " (" + c.detail() + ")").collect(Collectors.joining("; "));
        boolean overAmount = ra.hardChecks().stream().anyMatch(c -> c.name().startsWith("Amount") && !c.passed());
        Outcome o = Outcome.of("DENY_INELIGIBLE", "Hard check failed: " + failed, rootCause, overAmount
                ? "I'm not able to refund that amount for order" + oid + ". The most that can be refunded on this order is $"
                + format(ra.refundable()) + ". Would you like me to start a request for that amount?"
                : "I'm sorry, but order" + oid + " isn't eligible for a refund under our return policy (30 days from delivery, "
                + "excluding final-sale items).");
        o.setTemplateOnly(true);
        if (ra.fraudSignal()) o.escalate(TicketQueue.FRAUD, Priority.MEDIUM, "REVIEW_ACCOUNT");
        return o;
    }

    private static StepStatus statusOf(Decision d) {
        return switch (d) {
            case AUTO_APPROVE -> StepStatus.OK;
            case ASK_EVIDENCE -> StepStatus.INFO;
            case HELP_DESK_REVIEW -> StepStatus.WARN;
            default -> StepStatus.ERROR;
        };
    }

    private static String topSignals(RiskAssessment ra) {
        return ra.signals().stream().filter(s -> s.points() > 0)
                .sorted(Comparator.comparingInt(RiskAssessment.Signal::points).reversed())
                .limit(3).map(RiskAssessment.Signal::label).collect(Collectors.joining(", "));
    }
}
