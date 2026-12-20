package dev.nischal.portfolio.project1.service.agent.support;

import dev.nischal.portfolio.common.util.Dates;
import dev.nischal.portfolio.project1.dao.PaymentDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything the system knows about the customer's orders, sent to the LLM with each message so it
 * answers from real data. Only the first name is included (no email, no internal scores).
 */
@Component
public class CustomerContextBuilder {

    private final PaymentDao payments;
    private final ShipmentDao shipments;
    private final RefundDao refunds;

    public CustomerContextBuilder(PaymentDao payments, ShipmentDao shipments, RefundDao refunds) {
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
    }

    public Map<String, Object> build(Customer c, List<CustomerOrder> orders) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("customer", Map.of("firstName", c.firstName(), "customerSinceDays", c.accountAgeDays(), "vip", c.isVip()));
        List<Map<String, Object>> os = new ArrayList<>();
        for (CustomerOrder o : orders) {
            Map<String, Object> om = ToolViews.order(o);
            om.put("payments", payments.byOrder(o.getId()).stream()
                    .map(p -> Map.of("amount", p.getAmount(), "status", p.getStatus(), "method", p.getMethod())).toList());
            om.put("shipments", shipments.byOrder(o.getId()).stream()
                    .map(s -> Map.of("carrier", s.getCarrier(), "tracking", s.getTrackingNo(), "status", s.getStatus(),
                            "proofOfDelivery", s.getProofOfDelivery(), "lastScan", Dates.day(s.getLastScanAt()),
                            "lastScanLocation", String.valueOf(s.getLastScanLocation()))).toList());
            om.put("refunds", refunds.byOrder(o.getId()).stream()
                    .map(r -> Map.of("amount", r.getAmount(), "status", r.getStatus())).toList());
            os.add(om);
        }
        m.put("orders", os);
        return m;
    }
}
