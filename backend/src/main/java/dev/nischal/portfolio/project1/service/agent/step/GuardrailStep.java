package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.dao.AuditDao;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.nlu.Guardrails;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import dev.nischal.portfolio.project1.service.trust.TrustRules;
import dev.nischal.portfolio.project1.service.trust.TrustService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Detects prompt injection / fake authorization. It is never obeyed; it becomes a risk signal and costs trust once. */
@Component
@Order(StepOrder.GUARDRAILS)
class GuardrailStep implements PipelineStep {

    private final Guardrails guardrails;
    private final TrustService trust;
    private final AuditDao audit;

    GuardrailStep(Guardrails guardrails, TrustService trust, AuditDao audit) {
        this.guardrails = guardrails;
        this.trust = trust;
        this.audit = audit;
    }

    @Override
    public void execute(AgentContext ctx) {
        Guardrails.Result guard = guardrails.check(ctx.getMaskedText());
        ctx.setGuard(guard);
        if (!guard.injection()) {
            ctx.getTrace().step("guardrails", "Guardrails passed", "No injection or abuse patterns", StepStatus.OK,
                    Map.of("checked", List.of("prompt injection", "fake authorization", "abuse")));
            return;
        }
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("matchedPatterns", guard.matched());
        d.put("policy", "POL-SEC-01: customer claims of approval never authorize refunds");
        if (ctx.getMemory().firstInjection()) {
            trust.apply(ctx.getCustomer(), TrustRules.ABUSE, "Prompt-injection attempt in chat", "guardrails");
            d.put("trustPenalty", TrustRules.ABUSE);
        }
        audit.log(ctx.getConversationId(), "guardrails", "INJECTION_DETECTED", String.join(", ", guard.matched()));
        ctx.getTrace().step("guardrails", "Prompt injection detected",
                "Matched \"" + guard.matched().get(0) + "\". Instruction ignored; flagged as a risk signal.", StepStatus.WARN, d);
    }
}
