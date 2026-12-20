package dev.nischal.portfolio.project3.service.generation;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

/** Reads the JSON object out of a model reply, tolerating code fences or a sentence around it. */
public final class LlmJson {

    private LlmJson() {
    }

    public static Optional<JsonNode> object(JsonMapper json, String reply) {
        if (reply == null) return Optional.empty();
        int start = reply.indexOf('{');
        int end = reply.lastIndexOf('}');
        if (start < 0 || end <= start) return Optional.empty();
        try {
            JsonNode node = json.readTree(reply.substring(start, end + 1));
            return node != null && node.isObject() ? Optional.of(node) : Optional.empty();
        } catch (JacksonException e) {
            return Optional.empty();
        }
    }
}
