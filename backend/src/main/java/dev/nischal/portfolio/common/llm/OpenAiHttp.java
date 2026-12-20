package dev.nischal.portfolio.common.llm;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;

/** The one place that builds an authenticated OpenAI HTTP client, shared by the chat and embedding adapters. */
@Component
public class OpenAiHttp {

    private final RestClient client;

    public OpenAiHttp(LlmProperties props) {
        this.client = props.enabled() && props.hasKey() ? build(props) : null;
    }

    /** Empty when no API key is configured (or the LLM is switched off). */
    public Optional<RestClient> client() {
        return Optional.ofNullable(client);
    }

    private static RestClient build(LlmProperties props) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
        factory.setReadTimeout(Duration.ofSeconds(props.timeoutSeconds()));
        return RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + props.apiKey())
                .build();
    }
}
