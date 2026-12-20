package dev.nischal.portfolio.project1.service.agent.diagnosis;

import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import org.springframework.stereotype.Component;

/** Fallback for greetings and anything without a specific diagnoser. */
@Component
public class GeneralDiagnoser implements IntentDiagnoser {

    @Override
    public boolean supports(String intent) {
        return true;
    }

    @Override
    public Outcome diagnose(AgentContext ctx) {
        return Outcome.of("INFORM", "General question", "-",
                "Hi " + ctx.getCustomer().firstName() + "! I can help with order tracking, refunds, damaged or missing items, and billing questions. "
                        + "Tell me what's going on, ideally with your order number.");
    }
}
