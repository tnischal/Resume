package dev.nischal.portfolio.supportagent.web;

import dev.nischal.portfolio.supportagent.sandbox.TrafficSimulator;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Live store traffic feed: the random purchases, deliveries, returns and refunds of the "Live shopper" customers. */
@RestController
@RequestMapping("/api/p1/traffic")
public class TrafficController {

    private final TrafficSimulator traffic;

    public TrafficController(TrafficSimulator traffic) {
        this.traffic = traffic;
    }

    /** Events newer than {@code after}. Polling this also keeps the simulator awake (it idles when nobody watches). */
    @GetMapping
    public Map<String, Object> feed(@RequestParam(defaultValue = "0") long after) {
        return traffic.view(after);
    }

    @PostMapping("/pause")
    public Map<String, Object> pause() {
        traffic.setRunning(false);
        return traffic.view(Long.MAX_VALUE);
    }

    @PostMapping("/resume")
    public Map<String, Object> resume() {
        traffic.setRunning(true);
        return traffic.view(Long.MAX_VALUE);
    }
}
