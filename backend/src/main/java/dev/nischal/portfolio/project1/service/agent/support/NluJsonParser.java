package dev.nischal.portfolio.project1.service.agent.support;

import dev.nischal.portfolio.project1.service.nlu.NluResult;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Optional;

/** Reads the LLM's intent JSON; anything malformed or off-list is rejected so the rules win. */
@Component
public class NluJsonParser {

    private final JsonMapper json;

    public NluJsonParser(JsonMapper json) {
        this.json = json;
    }

    public Optional<NluResult> parse(String raw, NluResult fallback) {
        try {
            JsonNode n = json.readTree(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1));
            String intent = n.path("intent").asString("GENERAL");
            if (!NluResult.INTENTS.contains(intent)) return Optional.empty();
            Long orderId = n.hasNonNull("orderId") ? n.get("orderId").asLong() : null;
            BigDecimal amount = n.hasNonNull("amount") ? new BigDecimal(n.get("amount").asString()) : null;
            return Optional.of(new NluResult(intent, orderId, amount,
                    n.path("photoProvided").asBoolean(fallback.photoProvided()),
                    n.path("angry").asBoolean(fallback.angry()),
                    n.path("confidence").asDouble(0.9), "llm"));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}
