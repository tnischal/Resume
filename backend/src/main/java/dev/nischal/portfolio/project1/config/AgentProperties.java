package dev.nischal.portfolio.project1.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Support agent settings ({@code app.agent.*}).
 *
 * @param stepDelayMs small pause between pipeline steps so visitors can watch the trace stream in
 */
@ConfigurationProperties(prefix = "app.agent")
public record AgentProperties(long stepDelayMs) {
}
