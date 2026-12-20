package dev.nischal.portfolio.project2.service.protection.ratelimit;

/** Limits how fast one client may pull content (stops bulk scraping). */
public interface RateLimiter {

    /** @return true if the client identified by {@code clientKey} may make one more request now */
    boolean tryAcquire(String clientKey);
}
