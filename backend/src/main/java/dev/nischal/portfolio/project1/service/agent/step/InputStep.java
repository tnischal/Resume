package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.dao.ChatDao;
import dev.nischal.portfolio.project1.entity.enums.ChatRole;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.nlu.PiiMasker;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Stores the customer's message and masks PII before anything else (including the LLM) sees it. */
@Component
@Order(StepOrder.INPUT)
class InputStep implements PipelineStep {

    private final ChatDao chat;
    private final PiiMasker masker;

    InputStep(ChatDao chat, PiiMasker masker) {
        this.chat = chat;
        this.masker = masker;
    }

    @Override
    public void execute(AgentContext ctx) {
        chat.append(ctx.getConversationId(), ctx.customerId(), ChatRole.CUSTOMER, ctx.getRawText());
        PiiMasker.Masked masked = masker.mask(ctx.getRawText());
        ctx.setMaskedText(masked.text());
        ctx.getTrace().step("input", "Message received, PII masked",
                masked.masked().isEmpty() ? "No PII found" : "Masked: " + String.join(", ", masked.masked()), StepStatus.OK,
                Map.of("customerId", ctx.customerId(), "conversationId", ctx.getConversationId(),
                        "maskedText", masked.text(), "maskedEntities", masked.masked()));
    }
}
