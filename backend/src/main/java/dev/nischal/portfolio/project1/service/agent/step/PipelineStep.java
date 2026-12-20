package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.service.agent.model.AgentContext;

/**
 * One stage of the support agent pipeline. Steps run in {@link org.springframework.core.annotation.Order}
 * order; each reads what earlier steps put on the {@link AgentContext} and adds its own result.
 * A step may call {@link AgentContext#finish} to answer early, which skips the rest.
 */
public interface PipelineStep {
    void execute(AgentContext ctx);
}
