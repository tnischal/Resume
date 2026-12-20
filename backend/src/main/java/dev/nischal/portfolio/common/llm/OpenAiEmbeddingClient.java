package dev.nischal.portfolio.common.llm;

import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** OpenAI Embeddings API. Retries rate limits and server errors with exponential backoff. */
@Component
public class OpenAiEmbeddingClient implements EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiEmbeddingClient.class);
    private static final int MAX_ATTEMPTS = 6;
    private static final long FIRST_BACKOFF_MS = 1_000;

    private final OpenAiHttp openAi;
    private final EmbeddingProperties props;
    private final JsonMapper json;

    public OpenAiEmbeddingClient(OpenAiHttp openAi, EmbeddingProperties props, JsonMapper json) {
        this.openAi = openAi;
        this.props = props;
        this.json = json;
    }

    @Override
    public boolean available() {
        return openAi.client().isPresent();
    }

    @Override
    public String space() {
        return props.model() + "/" + props.dimensions();
    }

    @Override
    public EmbeddingResult embed(List<String> texts) {
        RestClient http = openAi.client().orElseThrow(() ->
                new ServiceUnavailableException("AI search is off: set OPENAI_API_KEY on the server."));
        String body = json.writeValueAsString(Map.of(
                "model", props.model(), "dimensions", props.dimensions(), "input", texts));
        for (int attempt = 1; ; attempt++) {
            try {
                JsonNode res = http.post().uri("/embeddings").contentType(MediaType.APPLICATION_JSON)
                        .body(body).retrieve().body(JsonNode.class);
                return parse(res, texts.size());
            } catch (RestClientResponseException | ResourceAccessException e) {
                if (attempt == MAX_ATTEMPTS || !retryable(e)) {
                    log.warn("Embedding call failed: {}", e.toString());
                    throw new ServiceUnavailableException("The AI search service is not responding. Please try again.", e);
                }
                sleep(FIRST_BACKOFF_MS << (attempt - 1));
            }
        }
    }

    private static boolean retryable(Exception e) {
        if (!(e instanceof RestClientResponseException response)) return true;
        HttpStatusCode status = response.getStatusCode();
        // An exhausted quota is also a 429, but waiting won't help.
        return status.is5xxServerError()
                || status.value() == 429 && !response.getResponseBodyAsString().contains("insufficient_quota");
    }

    private EmbeddingResult parse(JsonNode res, int expected) {
        float[][] vectors = new float[expected][];
        if (res != null) {
            for (JsonNode item : res.path("data")) {
                JsonNode values = item.path("embedding");
                float[] v = new float[values.size()];
                for (int i = 0; i < v.length; i++) v[i] = (float) values.get(i).asDouble();
                vectors[item.path("index").asInt()] = normalized(v);
            }
        }
        if (res == null || Arrays.stream(vectors).anyMatch(v -> v == null || v.length != props.dimensions())) {
            throw new ServiceUnavailableException("The AI search service returned an incomplete answer.");
        }
        long tokens = res.path("usage").path("total_tokens").asLong(0);
        return new EmbeddingResult(List.of(vectors), tokens, props.costUsd(tokens));
    }

    /** Unit length, so a dot product is the cosine similarity. */
    private static float[] normalized(float[] v) {
        double sum = 0;
        for (float x : v) sum += x * x;
        float norm = (float) Math.sqrt(sum);
        if (norm > 0) for (int i = 0; i < v.length; i++) v[i] /= norm;
        return v;
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceUnavailableException("Interrupted.", e);
        }
    }
}
