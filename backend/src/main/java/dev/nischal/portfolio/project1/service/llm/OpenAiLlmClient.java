package dev.nischal.portfolio.project1.service.llm;

import dev.nischal.portfolio.project1.config.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * OpenAI Responses API over plain HTTP (Spring RestClient).
 * The key comes from {@link LlmProperties#apiKey()} (env var or .env), never from the repo.
 * With no key the agent falls back to rule-based intent and templates, so the demo always works.
 */
@Component
public class OpenAiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiLlmClient.class);
    /** Reasoning models spend output tokens on thinking; keep room for the actual answer. */
    private static final int MIN_OUTPUT_TOKENS = 1500;

    private final LlmProperties props;
    private final LlmBudget budget;
    private final JsonMapper json;
    private final RestClient http;

    public OpenAiLlmClient(LlmProperties props, LlmBudget budget, JsonMapper json) {
        this.props = props;
        this.budget = budget;
        this.json = json;
        this.http = props.enabled() && props.hasKey() ? buildClient(props) : null;
        log.info("LLM {}", http == null ? "disabled (set OPENAI_API_KEY in .env to enable)" : "enabled: " + props.model());
    }

    private static RestClient buildClient(LlmProperties props) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
        factory.setReadTimeout(Duration.ofSeconds(45));
        return RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + props.apiKey())
                .build();
    }

    @Override
    public boolean available() {
        return http != null && budget.hasRoom();
    }

    @Override
    public String model() {
        return http == null ? "none (rule-based)" : props.model();
    }

    @Override
    public Optional<LlmCall> complete(String system, String userPrompt, int maxTokens) {
        if (http == null || !budget.tryConsume()) return Optional.empty();
        long t0 = System.currentTimeMillis();
        try {
            JsonNode res = http.post().uri("/responses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json.writeValueAsString(requestBody(system, userPrompt, maxTokens))) // sized, not chunked
                    .retrieve()
                    .body(JsonNode.class);
            return parse(res, system, userPrompt, System.currentTimeMillis() - t0);
        } catch (Exception e) {
            log.warn("LLM call failed: {}", e.toString());
            return Optional.empty();
        }
    }

    private Map<String, Object> requestBody(String system, String userPrompt, int maxTokens) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.model());
        body.put("instructions", system);
        body.put("input", userPrompt);
        body.put("max_output_tokens", Math.max(maxTokens, MIN_OUTPUT_TOKENS));
        body.put("store", false);
        return body;
    }

    /** Reads the text output; a refusal or empty text counts as failure. */
    private Optional<LlmCall> parse(JsonNode res, String system, String prompt, long latencyMs) {
        if (res == null) return Optional.empty();
        StringBuilder text = new StringBuilder();
        for (JsonNode item : res.path("output")) {
            if (!"message".equals(item.path("type").asString(""))) continue;
            for (JsonNode c : item.path("content")) {
                String type = c.path("type").asString("");
                if ("refusal".equals(type)) return Optional.empty();
                if ("output_text".equals(type)) text.append(c.path("text").asString(""));
            }
        }
        String reply = text.toString().trim();
        if (reply.isEmpty()) return Optional.empty();
        long in = res.path("usage").path("input_tokens").asLong(0);
        long out = res.path("usage").path("output_tokens").asLong(0);
        return Optional.of(new LlmCall(props.model(), system, prompt, reply, in, out, latencyMs, props.costUsd(in, out)));
    }
}
