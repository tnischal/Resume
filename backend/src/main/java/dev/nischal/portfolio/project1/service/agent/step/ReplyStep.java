package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.service.agent.Prompts;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import dev.nischal.portfolio.project1.service.agent.support.CustomerContextBuilder;
import dev.nischal.portfolio.project1.service.llm.LlmCall;
import dev.nischal.portfolio.project1.service.llm.LlmClient;
import dev.nischal.portfolio.project1.service.trust.TrustTier;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.Optional;

/**
 * Writes the customer-facing reply. With an LLM, the model gets the customer's full data, the decision
 * and a template draft; it may rephrase but never change the decision. Without one, the template is sent.
 */
@Component
@Order(StepOrder.REPLY)
class ReplyStep implements PipelineStep {

    private static final int MAX_TOKENS = 600;

    private final LlmClient llm;
    private final CustomerContextBuilder customerContext;
    private final JsonMapper json;

    ReplyStep(LlmClient llm, CustomerContextBuilder customerContext, JsonMapper json) {
        this.llm = llm;
        this.customerContext = customerContext;
        this.json = json;
    }

    @Override
    public void execute(AgentContext ctx) {
        Outcome out = ctx.getOutcome();
        boolean strict = out.isTemplateOnly() || (ctx.getTier() == TrustTier.LOW && out.isEscalated());
        Map<String, Object> data = ctx.getReplyData();
        data.put("mode", strict ? "STRICT (low trust / high risk: short, polite, no details)" : "NORMAL");
        String reply = out.getDraft();
        String source = "template";
        if (llm.available()) {
            Optional<LlmCall> call = llm.complete(strict ? Prompts.REPLY_SYSTEM_STRICT : Prompts.REPLY_SYSTEM, prompt(ctx, strict), MAX_TOKENS);
            if (call.isPresent()) {
                reply = call.get().response();
                source = "llm";
                data.put("llm", ctx.getLlmUsage().add(call.get()).traceView());
            } else {
                data.put("llm", "LLM failed; used the rule-based template");
            }
        } else {
            data.put("llm", "disabled (no OPENAI_API_KEY); used the rule-based template");
        }
        data.put("template", out.getDraft());
        data.put("final", reply);
        ctx.finish(reply, source, out.getDecision());
    }

    private String prompt(AgentContext ctx, boolean strict) {
        Outcome out = ctx.getOutcome();
        return Prompts.replyPrompt(ctx.getCustomer().getName(), out.getDecision(), strict, out.getFacts(),
                customerContext.build(ctx.getCustomer(), ctx.getOrders()), out.getDraft(), ctx.getMaskedText(), json);
    }
}
