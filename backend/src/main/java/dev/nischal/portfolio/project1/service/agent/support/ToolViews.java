package dev.nischal.portfolio.project1.service.agent.support;

import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Payment;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** How tool calls and their results appear in the trace inspector (PII masked). */
public final class ToolViews {
    private ToolViews() { }

    public static Map<String, Object> tool(String name, Object args, String sql, Object result) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tool", name);
        m.put("args", args);
        m.put("sql", sql);
        m.put("result", result);
        return m;
    }

    public static Map<String, Object> customer(Customer c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("email", "[EMAIL]");
        m.put("createdAt", c.getCreatedAt());
        m.put("trustScore", c.getTrustScore());
        m.put("flagged", c.isFlagged());
        m.put("vip", c.isVip());
        return m;
    }

    public static Map<String, Object> order(CustomerOrder o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("item", o.getItem());
        m.put("amount", o.getAmount());
        m.put("status", o.getStatus());
        m.put("createdAt", o.getCreatedAt());
        return m;
    }

    public static String payments(List<Payment> ps) {
        if (ps.isEmpty()) return "No payments";
        return ps.stream().map(p -> Money.usd(p.getAmount()) + " " + p.getStatus()).collect(Collectors.joining(", "));
    }
}
