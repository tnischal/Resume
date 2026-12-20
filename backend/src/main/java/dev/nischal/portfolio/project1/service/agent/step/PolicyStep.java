package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.policy.PolicyRetriever;
import dev.nischal.portfolio.project1.service.trace.StepStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Retrieves the store policies that apply (RAG). */
@Component
@Order(StepOrder.POLICY)
class PolicyStep implements PipelineStep {

    private static final int TOP_K = 2;

    private final PolicyRetriever policies;

    PolicyStep(PolicyRetriever policies) {
        this.policies = policies;
    }

    @Override
    public void execute(AgentContext ctx) {
        List<PolicyRetriever.Hit> hits = policies.retrieve(ctx.getNlu().intent(), ctx.getMaskedText(), TOP_K);
        ctx.getTrace().step("policy", "Policy retrieval (RAG)",
                hits.isEmpty() ? "No policy matched" : hits.stream().map(PolicyRetriever.Hit::id).collect(Collectors.joining(", ")),
                StepStatus.OK, Map.of("retriever", "keyword + intent scoring (pgvector embeddings in production)", "hits", hits));
    }
}
