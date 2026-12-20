package dev.nischal.portfolio.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Per-IP request limit for expensive endpoints (anything that may call the LLM).
 *
 * @param requestsPerMinute allowed requests per visitor per minute
 * @param paths             URL prefixes the limit applies to
 */
@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(int requestsPerMinute, List<String> paths) {
    public RateLimitProperties {
        if (requestsPerMinute <= 0) requestsPerMinute = 20;
        paths = paths == null ? List.of() : List.copyOf(paths);
    }
}
