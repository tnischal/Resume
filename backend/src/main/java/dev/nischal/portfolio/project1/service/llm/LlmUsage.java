package dev.nischal.portfolio.project1.service.llm;

/** Running token and cost totals for one customer message (several LLM calls). */
public final class LlmUsage {
    private long inputTokens;
    private long outputTokens;
    private double costUsd;

    public LlmCall add(LlmCall call) {
        inputTokens += call.inputTokens();
        outputTokens += call.outputTokens();
        costUsd += call.costUsd();
        return call;
    }

    public long inputTokens() { return inputTokens; }

    public long outputTokens() { return outputTokens; }

    public long totalTokens() { return inputTokens + outputTokens; }

    public double costUsd() { return costUsd; }
}
