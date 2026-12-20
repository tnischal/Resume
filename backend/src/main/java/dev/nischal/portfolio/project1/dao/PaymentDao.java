package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.project1.entity.Payment;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.repo.PaymentRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class PaymentDao extends TrackedDao<Payment, PaymentRepository> {

    private static final String DEFAULT_METHOD = "VISA ****4242";

    private final AuditDao audit;

    public PaymentDao(PaymentRepository repository, ChangeTracker tracker, AuditDao audit) {
        super(repository, tracker, "payments", "payment");
        this.audit = audit;
    }

    public Payment create(Long orderId, BigDecimal amount, PaymentStatus status, Instant at) {
        Payment p = new Payment();
        p.setOrderId(orderId);
        p.setAmount(amount);
        p.setStatus(status);
        p.setMethod(DEFAULT_METHOD);
        p.setCreatedAt(at);
        return insert(p);
    }

    public Payment updateStatus(Payment p, PaymentStatus status, String actor) {
        update(p, x -> x.setStatus(status));
        audit.log(actor, "PAYMENT_STATUS", "payment " + p.getId() + " -> " + status);
        return p;
    }

    public List<Payment> byOrder(Long orderId) {
        return repository.findByOrderIdOrderByIdAsc(orderId);
    }

    public List<Payment> byOrders(Collection<Long> orderIds) {
        return orderIds.isEmpty() ? List.of() : repository.findByOrderIdIn(orderIds);
    }

    /** The payment that actually took money for this order, if any. */
    public Optional<Payment> settledFor(Long orderId) {
        return byOrder(orderId).stream().filter(Payment::isSettled).findFirst();
    }
}
