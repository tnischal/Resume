package dev.nischal.portfolio.common.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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

    public OpenAiLlmClient(LlmProperties props, LlmBudget budget, JsonMapper json, OpenAiHttp openAi) {
        this.props = props;
        this.budget = budget;
        this.json = json;
        this.http = openAi.client().orElse(null);
        log.info("LLM {}", http == null ? "disabled (set OPENAI_API_KEY in .env to enable)" : "enabled: " + props.model());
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
        return complete(LlmRequest.text(system, userPrompt, maxTokens));
    }

    @Override
    public Optional<LlmCall> complete(LlmRequest request) {
        if (http == null || !budget.tryConsume()) return Optional.empty();
        long t0 = System.currentTimeMillis();
        String model = request.model() == null || request.model().isBlank() ? props.model() : request.model();
        try {
            JsonNode res = http.post().uri("/responses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json.writeValueAsString(requestBody(request, model))) // sized, not chunked
                    .retrieve()
                    .body(JsonNode.class);
            return parse(res, request, model, System.currentTimeMillis() - t0);
        } catch (Exception e) {
            log.warn("LLM call failed: {}", e.toString());
            return Optional.empty();
        }
    }

    private Map<String, Object> requestBody(LlmRequest request, String model) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("instructions", request.system());
        body.put("input", request.images().isEmpty() ? request.prompt() : multimodalInput(request));
        body.put("max_output_tokens", Math.max(request.maxTokens(), MIN_OUTPUT_TOKENS));
        if (request.webSearch()) body.put("tools", List.of(Map.of("type", "web_search")));
        body.put("store", false);
        return body;
    }

    /** One user message holding the text and every image. */
    private static List<Map<String, Object>> multimodalInput(LlmRequest request) {
        List<Map<String, Object>> content = new ArrayList<>();
        content.add(Map.of("type", "input_text", "text", request.prompt()));
        for (String image : request.images()) content.add(Map.of("type", "input_image", "image_url", image));
        return List.of(Map.of("role", "user", "content", content));
    }

    /** Reads the text output; a refusal or empty text counts as failure. Web citations are listed under the text. */
    private Optional<LlmCall> parse(JsonNode res, LlmRequest request, String model, long latencyMs) {
        if (res == null) return Optional.empty();
        StringBuilder text = new StringBuilder();
        Map<String, String> citations = new LinkedHashMap<>();
        for (JsonNode item : res.path("output")) {
            if (!"message".equals(item.path("type").asString(""))) continue;
            for (JsonNode c : item.path("content")) {
                String type = c.path("type").asString("");
                if ("refusal".equals(type)) return Optional.empty();
                if (!"output_text".equals(type)) continue;
                text.append(c.path("text").asString(""));
                for (JsonNode a : c.path("annotations")) {
                    if ("url_citation".equals(a.path("type").asString(""))) {
                        citations.putIfAbsent(a.path("url").asString(""), a.path("title").asString(""));
                    }
                }
            }
        }
        String reply = text.toString().trim();
        if (reply.isEmpty()) return Optional.empty();
        if (!citations.isEmpty()) reply += sourcesSection(citations);
        long in = res.path("usage").path("input_tokens").asLong(0);
        long out = res.path("usage").path("output_tokens").asLong(0);
        String prompt = request.images().isEmpty() ? request.prompt()
                : request.prompt() + "\n\n[+" + request.images().size() + " image(s)]";
        return Optional.of(new LlmCall(model, request.system(), prompt, reply, in, out, latencyMs, props.costUsd(in, out)));
    }

    private static String sourcesSection(Map<String, String> citations) {
        StringBuilder sb = new StringBuilder("\n\n## Web sources\n");
        citations.forEach((url, title) -> {
            if (!url.isBlank()) sb.append("- [").append(title.isBlank() ? url : title).append("](").append(url).append(")\n");
        });
        return sb.toString();
    }
}
