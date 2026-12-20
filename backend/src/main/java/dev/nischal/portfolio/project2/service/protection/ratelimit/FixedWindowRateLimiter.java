package dev.nischal.portfolio.project2.service.protection.ratelimit;

import dev.nischal.portfolio.project2.config.ReaderProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory fixed one-minute window per client. Good enough for a single instance;
 * replace with a Redis-backed {@link RateLimiter} if you scale out.
 */
@Component
public class FixedWindowRateLimiter implements RateLimiter {

    private static final long WINDOW_MS = 60_000L;
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int limit;
    private final Clock clock;

    @Autowired
    public FixedWindowRateLimiter(ReaderProperties properties) {
        this(properties.getProtection().getRequestsPerMinute(), Clock.systemUTC());
    }

    FixedWindowRateLimiter(int limit, Clock clock) {
        this.limit = limit;
        this.clock = clock;
    }

    @Override
    public boolean tryAcquire(String clientKey) {
        long now = clock.millis();
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> now - w.start >= WINDOW_MS);
        }
        Window window = windows.compute(clientKey, (k, w) -> {
            if (w == null || now - w.start >= WINDOW_MS) {
                return new Window(now, 1);
            }
            return new Window(w.start, w.count + 1);
        });
        return window.count <= limit;
    }

    private record Window(long start, int count) {
    }
}
