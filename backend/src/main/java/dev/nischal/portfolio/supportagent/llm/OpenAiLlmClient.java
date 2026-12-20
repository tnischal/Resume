package dev.nischal.portfolio.supportagent.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * OpenAI Responses API over plain HTTP (Spring RestClient).
 * The key is read from the OPENAI_API_KEY environment variable and is never stored in the repo.
 * With no key the agent falls back to rule-based intent and templates, so the demo always works.
 * A daily call cap protects the bill on a public playground.
 */
@Component
public class OpenAiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiLlmClient.class);

    private final RestClient http;
    private final JsonMapper json;
    private final String model;
    private final int dailyCap;
    private final double inPrice;
    private final double outPrice;
    private final AtomicInteger callsToday = new AtomicInteger();
    private volatile LocalDate day = LocalDate.now();

    public OpenAiLlmClient(@Value("${app.llm.enabled}") boolean enabled,
                           @Value("${app.llm.model}") String model,
                           @Value("${app.llm.base-url}") String baseUrl,
                           @Value("${app.llm.input-price-per-million}") double inPrice,
                           @Value("${app.llm.output-price-per-million}") double outPrice,
                           @Value("${app.llm.daily-call-cap}") int dailyCap,
                           JsonMapper json) {
        this.json = json;
        this.model = model;
        this.dailyCap = dailyCap;
        this.inPrice = inPrice;
        this.outPrice = outPrice;
        String key = System.getenv("OPENAI_API_KEY");
        if (enabled && key != null && !key.isBlank()) {
            var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
            factory.setReadTimeout(Duration.ofSeconds(45));
            this.http = RestClient.builder()
                    .baseUrl(baseUrl)
                    .requestFactory(factory)
                    .defaultHeader("Authorization", "Bearer " + key)
                    .build();
        } else {
            this.http = null;
        }
        log.info("LLM {}", http == null ? "disabled (set OPENAI_API_KEY to enable)" : "enabled: " + model);
    }

    @Override
    public boolean available() {
        if (http == null) return false;
        if (!LocalDate.now().equals(day)) {
            day = LocalDate.now();
            callsToday.set(0);
        }
        return callsToday.get() < dailyCap;
    }

    @Override
    public String model() {
        return http == null ? "none (rule-based)" : model;
    }

    @Override
    public Optional<LlmCall> complete(String system, String userPrompt, int maxTokens) {
        if (!available()) return Optional.empty();
        callsToday.incrementAndGet();
        long t0 = System.currentTimeMillis();
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("instructions", system);
            body.put("input", userPrompt);
            body.put("max_output_tokens", Math.max(maxTokens, 1500)); // room for reasoning tokens on reasoning models
            body.put("store", false);

            JsonNode res = http.post().uri("/responses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json.writeValueAsString(body)) // sized body (Content-Length) rather than chunked
                    .retrieve()
                    .body(JsonNode.class);
            if (res == null) return Optional.empty();

            StringBuilder text = new StringBuilder();
            for (JsonNode item : res.path("output")) {
                if (!"message".equals(item.path("type").asString(""))) continue;
                for (JsonNode c : item.path("content")) {
                    if ("output_text".equals(c.path("type").asString(""))) text.append(c.path("text").asString(""));
                    if ("refusal".equals(c.path("type").asString(""))) return Optional.empty();
                }
            }
            long in = res.path("usage").path("input_tokens").asLong(0);
            long out = res.path("usage").path("output_tokens").asLong(0);
            double cost = in * inPrice / 1_000_000 + out * outPrice / 1_000_000;
            String reply = text.toString().trim();
            if (reply.isEmpty()) return Optional.empty();
            return Optional.of(new LlmCall(model, system, userPrompt, reply, in, out, System.currentTimeMillis() - t0, cost));
        } catch (Exception e) {
            log.warn("LLM call failed: {}", e.toString());
            return Optional.empty();
        }
    }
}
