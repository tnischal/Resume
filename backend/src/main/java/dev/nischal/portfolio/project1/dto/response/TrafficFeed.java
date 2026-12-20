package dev.nischal.portfolio.project1.dto.response;

import java.util.List;
import java.util.Map;

/** Recent traffic events plus running totals per event type. */
public record TrafficFeed(boolean running, long lastId, List<TrafficEvent> events, Map<String, Integer> counts) {
}
