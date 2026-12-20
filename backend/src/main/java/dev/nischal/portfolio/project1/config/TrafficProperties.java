package dev.nischal.portfolio.project1.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Background store traffic ({@code app.traffic.*}).
 *
 * @param enabled       master switch
 * @param intervalMs    one random event per interval
 * @param maxOrders     stop creating new orders past this many (statuses keep moving)
 * @param idlePauseMs   pause when nobody has polled the feed for this long
 * @param warmUpEvents  events generated right after seeding so the shop already has history
 * @param feedSize      how many recent events the feed keeps
 */
@ConfigurationProperties(prefix = "app.traffic")
public record TrafficProperties(boolean enabled, long intervalMs, int maxOrders, long idlePauseMs,
                                int warmUpEvents, int feedSize) {
}
