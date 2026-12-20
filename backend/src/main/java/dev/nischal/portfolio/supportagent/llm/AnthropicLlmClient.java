package dev.nischal.portfolio.supportagent.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Claude via the official Anthropic Java SDK. Optional: with no ANTHROPIC_API_KEY the
 * agent runs on rule-based NLU and templates, so the public playground costs nothing by default.
 * A daily call cap protects the bill when the key is set.
 */
@Component
public class AnthropicLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(AnthropicLlmClient.class);

    private final AnthropicClient client;
    private final String model;
    private final int dailyCap;
    private final AtomicInteger callsToday = new AtomicInteger();
    private volatile LocalDate day = LocalDate.now();

    public AnthropicLlmClient(@Value("${app.llm.enabled}") boolean enabled,
                              @Value("${app.llm.model}") String model,
                              @Value("${app.llm.daily-call-cap}") int dailyCap) {
        this.model = model;
        this.dailyCap = dailyCap;
        String key = System.getenv("ANTHROPIC_API_KEY");
        this.client = enabled && key != null && !key.isBlank() ? AnthropicOkHttpClient.fromEnv() : null;
        log.info("LLM {}", client == null ? "disabled (rule-based mode)" : "enabled: " + model);
    }

    @Override
    public boolean available() {
        if (client == null) return false;
        if (!LocalDate.now().equals(day)) {
            day = LocalDate.now();
            callsToday.set(0);
        }
        return callsToday.get() < dailyCap;
    }

    @Override
    public String model() {
        return client == null ? "none (rule-based)" : model;
    }

    @Override
    public Optional<LlmCall> complete(String system, String userPrompt, int maxTokens) {
        if (!available()) return Optional.empty();
        callsToday.incrementAndGet();
        long t0 = System.currentTimeMillis();
        try {
            MessageCreateParams params = MessageCreateParams.builder()
                    .model(model)
                    .maxTokens((long) maxTokens)
                    .system(system)
                    // Short extraction / rewrite tasks: low effort keeps latency and cost down.
                    .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                    .addUserMessage(userPrompt)
                    .build();
            Message res = client.messages().create(params);
            if (res.stopReason().filter(r -> r.equals(StopReason.REFUSAL)).isPresent()) {
                log.warn("LLM refused; falling back to deterministic path");
                return Optional.empty();
            }
            String text = res.content().stream()
                    .flatMap(b -> b.text().stream())
                    .map(t -> t.text())
                    .collect(Collectors.joining("\n")).trim();
            long in = res.usage().inputTokens();
            long out = res.usage().outputTokens();
            // Opus 5.5 list price: $4 / $20 per million tokens.
            double cost = in * 4.0 / 1_000_000 + out * 20.0 / 1_000_000;
            return Optional.of(new LlmCall(model, system, userPrompt, text, in, out, System.currentTimeMillis() - t0, cost));
        } catch (Exception e) {
            log.warn("LLM call failed: {}", e.toString());
            return Optional.empty();
        }
    }
}
