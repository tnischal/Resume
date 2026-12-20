package dev.nischal.portfolio.project1.service.admin;

import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dto.response.CustomerSummary;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.service.trust.TrustTier;
import org.springframework.stereotype.Component;

/** Entity to API view. Email and other PII never leave the backend. */
@Component
public class CustomerMapper {

    private final OrderDao orders;

    public CustomerMapper(OrderDao orders) {
        this.orders = orders;
    }

    public CustomerSummary toSummary(Customer c) {
        return new CustomerSummary(c.getId(), c.getName(), c.getPersona(), c.getPersonaHint(), c.getTrustScore(),
                TrustTier.of(c.getTrustScore()), c.isFlagged(), c.isVip(), c.accountAgeDays(), orders.countByCustomer(c.getId()));
    }
}
