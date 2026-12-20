package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.dto.event.OrderStatusChanged;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.repo.OrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Repository
public class OrderDao extends TrackedDao<CustomerOrder, OrderRepository> {

    private final AuditDao audit;
    private final ApplicationEventPublisher events;

    public OrderDao(OrderRepository repository, ChangeTracker tracker, AuditDao audit, ApplicationEventPublisher events) {
        super(repository, tracker, "orders", "order");
        this.audit = audit;
        this.events = events;
    }

    /** Creates an order with the next free order number (or {@code id} when the caller fixes it, e.g. seed data). */
    public synchronized CustomerOrder create(Long id, Long customerId, String item, BigDecimal amount,
                                             OrderStatus status, int daysAgo, String actor) {
        CustomerOrder o = new CustomerOrder();
        o.setId(id != null ? id : repository.maxId() + 1);
        o.setCustomerId(customerId);
        o.setItem(item);
        o.setAmount(amount);
        o.setStatus(status);
        o.setCreatedAt(Instant.now().minus(Duration.ofDays(daysAgo)));
        insert(o);
        audit.log(actor, "ORDER_CREATED", "order #" + o.getId() + " " + item + " " + Money.usd(amount));
        return o;
    }

    /** Changes the status and publishes {@link OrderStatusChanged} so listeners (e.g. Trust Score) can react. */
    public CustomerOrder updateStatus(CustomerOrder o, OrderStatus status, String actor) {
        OrderStatus old = o.getStatus();
        if (old == status) return o;
        update(o, x -> x.setStatus(status));
        audit.log(actor, "ORDER_STATUS", "order #" + o.getId() + " " + old + " -> " + status);
        events.publishEvent(new OrderStatusChanged(o, old, status, actor));
        return o;
    }

    public List<CustomerOrder> byCustomer(Long customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public List<CustomerOrder> byCustomers(Collection<Long> customerIds) {
        return customerIds.isEmpty() ? List.of() : repository.findByCustomerIdIn(customerIds);
    }

    public long countByCustomer(Long customerId) {
        return repository.countByCustomerId(customerId);
    }
}
