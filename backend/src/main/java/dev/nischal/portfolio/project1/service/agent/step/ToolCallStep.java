package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.common.util.Dates;
import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.PaymentDao;
import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.dao.ShipmentDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Payment;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.support.ToolViews;
import dev.nischal.portfolio.project1.service.nlu.NluResult;
import dev.nischal.portfolio.project1.service.trace.StepRecorder;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The agent's tools: read the customer, their orders, and the payment / shipment / refund rows of the
 * order in question. Facts always come from here, never from the LLM.
 */
@Component
@Order(StepOrder.TOOLS)
class ToolCallStep implements PipelineStep {

    private final OrderDao orders;
    private final PaymentDao payments;
    private final ShipmentDao shipments;
    private final RefundDao refunds;

    ToolCallStep(OrderDao orders, PaymentDao payments, ShipmentDao shipments, RefundDao refunds) {
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
    }

    @Override
    public void execute(AgentContext ctx) {
        StepRecorder trace = ctx.getTrace();
        Customer customer = ctx.getCustomer();
        Long customerId = customer.getId();
        trace.step("tools", "Tool call: getCustomer(" + customerId + ")",
                customer.getName() + ", customer since " + Dates.day(customer.getCreatedAt()), StepStatus.OK,
                ToolViews.tool("getCustomer", Map.of("id", customerId),
                        "SELECT * FROM customers WHERE id = " + customerId, ToolViews.customer(customer)));

        List<CustomerOrder> mine = orders.byCustomer(customerId);
        ctx.setOrders(mine);
        trace.step("tools", "Tool call: listOrders(customer=" + customerId + ")", mine.size() + " order(s) on account", StepStatus.OK,
                ToolViews.tool("listOrders", Map.of("customerId", customerId),
                        "SELECT * FROM orders WHERE customer_id = " + customerId + " ORDER BY created_at DESC",
                        mine.stream().map(ToolViews::order).toList()));

        resolveOrder(ctx);
        if (ctx.getOrder() != null) loadOrderDetails(ctx);
    }

    /** Uses the order number the customer gave, or picks the most relevant order for the intent. */
    private void resolveOrder(AgentContext ctx) {
        NluResult nlu = ctx.getNlu();
        if (nlu.orderId() != null) {
            Optional<CustomerOrder> o = orders.find(nlu.orderId());
            boolean found = o.isPresent();
            boolean belongs = o.map(x -> x.getCustomerId().equals(ctx.customerId())).orElse(false);
            ctx.setOrderFound(found);
            ctx.setOrderBelongsToCustomer(belongs);
            ctx.setOrder(belongs ? o.get() : null);
            ctx.getTrace().step("tools", "Tool call: getOrder(" + nlu.orderId() + ")",
                    !found ? "Not found" : belongs ? "Found, belongs to customer" : "Exists but belongs to another account",
                    found && belongs ? StepStatus.OK : StepStatus.WARN,
                    ToolViews.tool("getOrder", Map.of("id", nlu.orderId()), "SELECT * FROM orders WHERE id = " + nlu.orderId(),
                            belongs ? ToolViews.order(o.get()) : Map.of("found", found, "ownedByCaller", false)));
        } else if (!"GENERAL".equals(nlu.intent())) {
            CustomerOrder picked = pickOrder(nlu.intent(), ctx.getOrders());
            ctx.setOrder(picked);
            ctx.setOrderFound(picked != null);
            ctx.setOrderBelongsToCustomer(picked != null);
            ctx.getTrace().step("tools", "Resolve order from context",
                    picked == null ? "Customer has no matching order" : "No order number given; picked #" + picked.getId() + " (" + picked.getItem() + ")",
                    picked == null ? StepStatus.WARN : StepStatus.INFO,
                    Map.of("strategy", "most recent order relevant to intent " + nlu.intent(),
                            "picked", picked == null ? "none" : picked.getId()));
        }
    }

    private void loadOrderDetails(AgentContext ctx) {
        Long oid = ctx.getOrder().getId();
        List<Payment> pays = payments.byOrder(oid);
        List<Shipment> ships = shipments.byOrder(oid);
        List<Refund> refs = refunds.byOrder(oid);
        ctx.setPayments(pays);
        ctx.setShipments(ships);
        ctx.setRefunds(refs);
        StepRecorder trace = ctx.getTrace();
        trace.step("tools", "Tool call: getPayments(order=" + oid + ")", ToolViews.payments(pays), StepStatus.OK,
                ToolViews.tool("getPayments", Map.of("orderId", oid), "SELECT * FROM payments WHERE order_id = " + oid, pays));
        trace.step("tools", "Tool call: getShipment(order=" + oid + ")",
                ships.isEmpty() ? "No shipment" : ships.get(0).getStatus() + ", last scan " + Dates.day(ships.get(0).getLastScanAt()),
                StepStatus.OK, ToolViews.tool("getShipment", Map.of("orderId", oid), "SELECT * FROM shipments WHERE order_id = " + oid, ships));
        trace.step("tools", "Tool call: getRefunds(order=" + oid + ")",
                refs.isEmpty() ? "No refunds" : refs.stream().map(r -> Money.usd(r.getAmount()) + " " + r.getStatus()).collect(Collectors.joining(", ")),
                StepStatus.OK, ToolViews.tool("getRefunds", Map.of("orderId", oid), "SELECT * FROM refunds WHERE order_id = " + oid, refs));
    }

    private CustomerOrder pickOrder(String intent, List<CustomerOrder> mine) {
        if (mine.isEmpty()) return null;
        return mine.stream().filter(o -> relevant(intent, o)).findFirst().orElse(mine.get(0));
    }

    private boolean relevant(String intent, CustomerOrder o) {
        return switch (intent) {
            case "REFUND_STATUS" -> !refunds.byOrder(o.getId()).isEmpty();
            case "DOUBLE_CHARGE" -> payments.byOrder(o.getId()).stream().filter(p -> p.getStatus() == PaymentStatus.CAPTURED).count() > 1;
            case "NOT_RECEIVED", "ORDER_STATUS" -> o.getStatus() == OrderStatus.SHIPPED || o.getStatus() == OrderStatus.DELIVERED;
            case "DAMAGED_ITEM", "REFUND_REQUEST" -> o.getStatus() == OrderStatus.DELIVERED;
            default -> true;
        };
    }
}
