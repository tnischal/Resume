package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.Ticket;
import dev.nischal.portfolio.project1.service.trust.TrustRules;
import dev.nischal.portfolio.project1.service.trust.TrustService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Fraud team confirms the claim was false: trust penalty and the account stays flagged. */
@Component
public class ConfirmFraudAction implements TicketAction {

    private final CustomerDao customers;
    private final TrustService trust;

    public ConfirmFraudAction(CustomerDao customers, TrustService trust) {
        this.customers = customers;
        this.trust = trust;
    }

    @Override
    public Set<String> codes() {
        return Set.of("DENY_AND_FLAG", "FLAG_ACCOUNT", "REVIEW_ACCOUNT");
    }

    @Override
    public List<String> execute(Ticket t, String actor) {
        Customer c = customers.get(t.getCustomerId());
        trust.apply(c, TrustRules.FALSE_CLAIM, "Refund claim confirmed false by Fraud team (T-" + t.getId() + ")", actor);
        customers.setFlagged(c, true);
        return List.of("Fraud confirmed: trust " + TrustRules.FALSE_CLAIM + ", account stays flagged");
    }

    @Override
    public String customerReply(BigDecimal amount) {
        return "After reviewing your request, we're unable to approve a refund for this claim. If you have additional documentation, please reply with it.";
    }
}
