package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.repo.RefundRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Repository
public class RefundDao extends TrackedDao<Refund, RefundRepository> {

    private final AuditDao audit;

    public RefundDao(RefundRepository repository, ChangeTracker tracker, AuditDao audit) {
        super(repository, tracker, "refunds", "refund");
        this.audit = audit;
    }

    public Refund create(Long orderId, BigDecimal amount, RefundStatus status, String reason, String errorCode,
                         Instant at, String actor) {
        Refund r = new Refund();
        r.setOrderId(orderId);
        r.setAmount(amount);
        r.setStatus(status);
        r.setReason(reason);
        r.setErrorCode(errorCode);
        r.setCreatedAt(at);
        r.setUpdatedAt(at == null ? Instant.now() : at);
        insert(r);
        audit.log(actor, "REFUND_CREATED", "refund on #" + orderId + " " + Money.usd(amount) + " " + status);
        return r;
    }

    public Refund updateStatus(Refund r, RefundStatus status, String errorCode, String actor) {
        update(r, x -> {
            if (status != null) x.setStatus(status);
            x.setErrorCode(errorCode);
            x.setUpdatedAt(Instant.now());
        });
        audit.log(actor, "REFUND_STATUS", "refund " + r.getId() + " -> " + r.getStatus());
        return r;
    }

    public List<Refund> byOrder(Long orderId) {
        return repository.findByOrderIdOrderByIdAsc(orderId);
    }

    public List<Refund> byOrders(Collection<Long> orderIds) {
        return orderIds.isEmpty() ? List.of() : repository.findByOrderIdIn(orderIds);
    }

    /** Money already approved, processing or paid back on this order. */
    public BigDecimal refundedTotal(Long orderId) {
        return byOrder(orderId).stream().filter(Refund::countsAsRefunded)
                .map(Refund::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
