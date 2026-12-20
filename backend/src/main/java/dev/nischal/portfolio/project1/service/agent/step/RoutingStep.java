package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.entity.enums.Priority;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Final routing: which team, and how urgent (angry tone and VIP customers bump priority). */
@Component
@Order(StepOrder.ROUTING)
class RoutingStep implements PipelineStep {

    @Override
    public void execute(AgentContext ctx) {
        Outcome out = ctx.getOutcome();
        Priority priority = out.getPriority();
        List<String> bumps = new ArrayList<>();
        if (out.isEscalated()) {
            if (ctx.getNlu().angry()) { priority = priority.bump(); bumps.add("angry tone"); }
            if (ctx.getCustomer().isVip()) { priority = priority.bump(); bumps.add("VIP customer"); }
        }
        out.setPriority(priority);
        Map<String, Object> routing = new LinkedHashMap<>();
        routing.put("decision", out.getDecision());
        routing.put("queue", out.isEscalated() ? out.getQueue() : "none (resolved by bot)");
        routing.put("priority", priority);
        routing.put("priorityBumps", bumps);
        routing.put("rule", out.getRule());
        routing.put("rootCause", out.getRootCause());
        ctx.getTrace().step("decision", "Decision: " + out.getDecision(),
                out.isEscalated() ? "Route to " + out.getQueue() + " (" + priority + ")" : "Resolved automatically",
                out.getDecision().contains("FRAUD") || out.getDecision().contains("DENY") ? StepStatus.ERROR
                        : out.isEscalated() ? StepStatus.WARN : StepStatus.OK, routing);
    }
}
