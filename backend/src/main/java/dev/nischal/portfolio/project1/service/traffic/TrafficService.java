package dev.nischal.portfolio.project1.service.traffic;

import dev.nischal.portfolio.project1.dto.response.TrafficFeed;

/** Background store traffic for the "Live shopper" customers. */
public interface TrafficService {

    /** Persona given to the customers the simulator shops for. */
    String LIVE_SHOPPER = "Live shopper";

    /** Events newer than {@code afterId}. Reading the feed also keeps the simulator awake. */
    TrafficFeed feed(long afterId);

    TrafficFeed pause();

    TrafficFeed resume();

    /** Generates the configured number of events at once so a freshly seeded shop already has history. */
    void warmUp();

    /** Runs {@code work} while no traffic tick can run (used by the sandbox reset). */
    void runExclusively(Runnable work);
}
