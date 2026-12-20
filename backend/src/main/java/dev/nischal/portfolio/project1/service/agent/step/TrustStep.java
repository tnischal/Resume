package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.TrustEvent;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.CustomerFacts;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import dev.nischal.portfolio.project1.service.trust.TrustService;
import dev.nischal.portfolio.project1.service.trust.TrustTier;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Loads the Trust Score and the 12-month facts that drive risk and reply style. */
@Component
@Order(StepOrder.TRUST)
class TrustStep implements PipelineStep {

    private static final int RECENT_EVENTS = 5;

    private final TrustService trust;
    private final RefundDao refunds;

    TrustStep(TrustService trust, RefundDao refunds) {
        this.trust = trust;
        this.refunds = refunds;
    }

    @Override
    public void execute(AgentContext ctx) {
        Customer c = ctx.getCustomer();
        CustomerFacts facts = facts(c, ctx.getOrders());
        TrustTier tier = TrustTier.of(c.getTrustScore());
        ctx.setFacts(facts);
        ctx.setTier(tier);
        List<TrustEvent> history = trust.history(c.getId());
        ctx.getTrace().step("trust", "Trust score " + c.getTrustScore() + " (" + tier + ")",
                facts.orders12m() + " orders / " + facts.refunded12m() + " refunded in 12 mo, account " + facts.accountAgeDays() + " days old",
                tier == TrustTier.LOW ? StepStatus.WARN : StepStatus.OK,
                Map.of("score", c.getTrustScore(), "tier", tier, "facts", facts,
                        "recentEvents", history.subList(Math.max(0, history.size() - RECENT_EVENTS), history.size()),
                        "replyStyle", tier == TrustTier.LOW ? "fixed polite template (LLM freedom reduced)" : "normal"));
    }

    /** Live sandbox rows plus the customer's summarised history from before the sandbox. */
    private CustomerFacts facts(Customer c, List<CustomerOrder> mine) {
        Instant yearAgo = Instant.now().minus(Duration.ofDays(365));
        Instant monthAgo = Instant.now().minus(Duration.ofDays(30));
        List<CustomerOrder> recent = mine.stream().filter(o -> o.getCreatedAt().isAfter(yearAgo)).toList();
        List<Refund> rs = refunds.byOrders(recent.stream().map(CustomerOrder::getId).toList());
        int refundedOrders = (int) rs.stream().map(Refund::getOrderId).distinct().count();
        int claims30 = (int) rs.stream().filter(r -> r.getCreatedAt().isAfter(monthAgo)).count();
        return new CustomerFacts(c.accountAgeDays(), recent.size() + c.getPastOrders12m(),
                refundedOrders + c.getPastReturns12m(), claims30 + c.getPastClaims30d());
    }
}
