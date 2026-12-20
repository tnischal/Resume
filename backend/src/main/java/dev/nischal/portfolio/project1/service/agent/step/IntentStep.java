package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.service.agent.Prompts;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.support.NluJsonParser;
import dev.nischal.portfolio.project1.service.llm.LlmCall;
import dev.nischal.portfolio.project1.service.llm.LlmClient;
import dev.nischal.portfolio.project1.service.nlu.NluResult;
import dev.nischal.portfolio.project1.service.nlu.RuleBasedNlu;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Works out what the customer wants (intent, order number, amount). LLM when available, rules otherwise. */
@Component
@Order(StepOrder.INTENT)
class IntentStep implements PipelineStep {

    private static final int MAX_TOKENS = 400;

    private final RuleBasedNlu rules;
    private final LlmClient llm;
    private final NluJsonParser parser;

    IntentStep(RuleBasedNlu rules, LlmClient llm, NluJsonParser parser) {
        this.rules = rules;
        this.llm = llm;
        this.parser = parser;
    }

    @Override
    public void execute(AgentContext ctx) {
        NluResult ruleNlu = rules.parse(ctx.getMaskedText());
        NluResult nlu = ruleNlu;
        Map<String, Object> data = new LinkedHashMap<>();
        if (llm.available()) {
            Optional<LlmCall> call = llm.complete(Prompts.NLU_SYSTEM, ctx.getMaskedText(), MAX_TOKENS);
            Optional<NluResult> parsed = call.flatMap(c -> parser.parse(c.response(), ruleNlu));
            if (parsed.isPresent()) {
                data.put("llm", ctx.getLlmUsage().add(call.get()).traceView());
                nlu = parsed.get();
            } else {
                data.put("llm", "LLM unavailable or invalid JSON; used rule-based fallback");
            }
        }
        ctx.setNlu(nlu);
        data.put("intent", nlu.intent());
        data.put("confidence", nlu.confidence());
        data.put("orderId", nlu.orderId());
        data.put("amount", nlu.amount());
        data.put("photoProvided", nlu.photoProvided());
        data.put("angryTone", nlu.angry());
        data.put("source", nlu.source());
        ctx.getTrace().step("nlu", "Intent: " + nlu.intent(),
                "confidence " + nlu.confidence() + (nlu.orderId() != null ? ", order #" + nlu.orderId() : "")
                        + (nlu.amount() != null ? ", amount $" + nlu.amount() : "") + " (" + nlu.source() + ")",
                StepStatus.OK, data);
    }
}
