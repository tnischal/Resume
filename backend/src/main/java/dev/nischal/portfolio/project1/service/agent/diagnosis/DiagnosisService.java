package dev.nischal.portfolio.project1.service.agent.diagnosis;

import dev.nischal.portfolio.project1.entity.enums.TicketQueue;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static dev.nischal.portfolio.common.util.Money.format;

/** Picks the diagnoser for the intent (the general one last) and records the root cause in the trace. */
@Component
public class DiagnosisService {

    private final List<IntentDiagnoser> specific;
    private final GeneralDiagnoser general;

    public DiagnosisService(List<IntentDiagnoser> diagnosers, GeneralDiagnoser general) {
        this.specific = diagnosers.stream().filter(d -> d != general).toList();
        this.general = general;
    }

    public Outcome diagnose(AgentContext ctx) {
        String intent = ctx.getNlu().intent();
        Outcome o;
        if (ctx.getOrder() == null && !"GENERAL".equals(intent)) {
            o = Outcome.of("NEED_ORDER", "No order resolved", "No matching order on account",
                    "I couldn't find an order on your account for that. Could you share the order number (for example #1042)?");
        } else {
            o = specific.stream().filter(d -> d.supports(intent)).findFirst().orElse(general).diagnose(ctx);
        }
        if (ctx.getOrder() != null) {
            var order = ctx.getOrder();
            o.getFacts().put("order", "#" + order.getId() + " " + order.getItem() + " ($" + format(order.getAmount()) + ")");
        }
        ctx.getTrace().step("diagnosis", "Root cause analysis", o.getRootCause(),
                o.getQueue() == TicketQueue.ENGINEERING ? StepStatus.ERROR : o.isEscalated() ? StepStatus.WARN : StepStatus.OK,
                Map.of("intent", intent, "rootCause", o.getRootCause(), "rule", o.getRule(), "facts", o.getFacts()));
        return o;
    }
}
