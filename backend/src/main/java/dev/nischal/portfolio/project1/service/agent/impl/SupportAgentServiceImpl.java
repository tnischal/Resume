package dev.nischal.portfolio.project1.service.agent.impl;

import dev.nischal.portfolio.project1.config.AgentProperties;
import dev.nischal.portfolio.project1.dao.ChangeTracker;
import dev.nischal.portfolio.project1.dao.ChatDao;
import dev.nischal.portfolio.project1.dao.CustomerDao;
import dev.nischal.portfolio.project1.dto.DbChange;
import dev.nischal.portfolio.project1.dto.response.AgentResult;
import dev.nischal.portfolio.project1.entity.ChatMessage;
import dev.nischal.portfolio.project1.entity.enums.ChatRole;
import dev.nischal.portfolio.project1.service.agent.ConversationMemory;
import dev.nischal.portfolio.project1.service.agent.SupportAgentService;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.step.PipelineStep;
import dev.nischal.portfolio.project1.service.llm.LlmClient;
import dev.nischal.portfolio.project1.service.llm.LlmUsage;
import dev.nischal.portfolio.project1.service.trace.StepRecorder;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import dev.nischal.portfolio.project1.service.trace.TraceSink;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Orchestrator only: builds the context, runs the {@link PipelineStep}s in order, then saves the bot
 * reply and assembles the result. All decisions live in the steps.
 */
@Service
public class SupportAgentServiceImpl implements SupportAgentService {

    private final List<PipelineStep> steps;
    private final CustomerDao customers;
    private final ChatDao chat;
    private final ConversationMemory memory;
    private final LlmClient llm;
    private final ChangeTracker tracker;
    private final AgentProperties props;

    /** Spring injects the steps sorted by their {@code @Order}. */
    public SupportAgentServiceImpl(List<PipelineStep> steps, CustomerDao customers, ChatDao chat, ConversationMemory memory,
                                   LlmClient llm, ChangeTracker tracker, AgentProperties props) {
        this.steps = steps;
        this.customers = customers;
        this.chat = chat;
        this.memory = memory;
        this.llm = llm;
        this.tracker = tracker;
        this.props = props;
    }

    @Override
    public AgentResult handle(String conversationId, Long customerId, String message, TraceSink sink) {
        tracker.start();
        AgentContext ctx = new AgentContext(conversationId, customers.get(customerId), message,
                memory.of(conversationId), new StepRecorder(sink, props.stepDelayMs()));
        for (PipelineStep step : steps) {
            step.execute(ctx);
            if (ctx.isFinished()) break;
        }
        return complete(ctx);
    }

    private AgentResult complete(AgentContext ctx) {
        boolean human = "human".equals(ctx.getReplySource());
        if (!human) chat.append(ctx.getConversationId(), ctx.customerId(), ChatRole.BOT, ctx.getReply());

        Map<String, Object> stats = stats(ctx, human);
        ctx.getReplyData().put("stats", stats);
        LlmUsage usage = ctx.getLlmUsage();
        ctx.getTrace().step("reply",
                human ? "No bot reply (human is handling)" : "Reply sent (" + ctx.getReplySource() + ")",
                human ? "Waiting for the help desk specialist" : stats.get("latencyMs") + " ms total, " + usage.totalTokens() + " tokens",
                StepStatus.OK, ctx.getReplyData());

        List<DbChange> diff = tracker.drain();
        stats.put("rowsChanged", diff.size());
        return new AgentResult(ctx.getConversationId(), ctx.getReply(), ctx.getReplySource(), ctx.getDecision(),
                diff, ctx.getTrace().events(), stats);
    }

    private Map<String, Object> stats(AgentContext ctx, boolean human) {
        LlmUsage usage = ctx.getLlmUsage();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("latencyMs", System.currentTimeMillis() - ctx.getStartedAtMs());
        stats.put("llmModel", human ? "none (human handling)" : llm.model());
        stats.put("inputTokens", usage.inputTokens());
        stats.put("outputTokens", usage.outputTokens());
        stats.put("costUsd", BigDecimal.valueOf(usage.costUsd()).setScale(5, RoundingMode.HALF_UP));
        return stats;
    }

    @Override
    public List<ChatMessage> conversation(String conversationId) {
        return chat.conversation(conversationId);
    }

    @Override
    public void resetConversations() {
        memory.clear();
    }
}
