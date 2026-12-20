package dev.nischal.portfolio.project1.service.llm;

import java.util.LinkedHashMap;
import java.util.Map;

/** Everything about one LLM call, surfaced in the raw inspector. */
public record LlmCall(String model, String system, String prompt, String response,
                      long inputTokens, long outputTokens, long latencyMs, double costUsd) {

    /** The call as shown in the trace inspector (prompt, response, tokens, cost). */
    public Map<String, Object> traceView() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("model", model);
        m.put("system", system);
        m.put("prompt", prompt);
        m.put("response", response);
        m.put("inputTokens", inputTokens);
        m.put("outputTokens", outputTokens);
        m.put("latencyMs", latencyMs);
        m.put("costUsd", costUsd);
        return m;
    }
}
