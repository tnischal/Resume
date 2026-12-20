package dev.nischal.portfolio.project1.service.traffic;

import dev.nischal.portfolio.project1.config.TrafficProperties;
import dev.nischal.portfolio.project1.dto.response.TrafficEvent;
import dev.nischal.portfolio.project1.entity.Customer;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** In-memory event log of recent store traffic (a stand-in for reading the Kafka topics). Thread-safe. */
@Component
public class TrafficEventLog {

    private final int capacity;
    private final Deque<TrafficEvent> events = new ArrayDeque<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();
    private long nextId = 1;

    public TrafficEventLog(TrafficProperties props) {
        this.capacity = Math.max(10, props.feedSize());
    }

    public synchronized void publish(StoreEventType type, Customer customer, Long orderId, String text) {
        events.addLast(new TrafficEvent(nextId++, Instant.now(), customer == null ? "?" : customer.getName(),
                customer == null ? null : customer.getId(), orderId, type.name(), type.topic(), type.producer(), type.consumers(), text));
        while (events.size() > capacity) events.removeFirst();
        counts.merge(type.name(), 1, Integer::sum);
    }

    public synchronized List<TrafficEvent> after(long id) {
        return events.stream().filter(e -> e.id() > id).toList();
    }

    public synchronized Map<String, Integer> counts() {
        return new LinkedHashMap<>(counts);
    }

    public synchronized long lastId() {
        return nextId - 1;
    }

    public synchronized void clear() {
        events.clear();
        counts.clear();
    }
}
