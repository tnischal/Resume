package dev.nischal.portfolio.project1.api;

import dev.nischal.portfolio.project1.dto.response.TrafficFeed;
import dev.nischal.portfolio.project1.service.traffic.TrafficService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Live store traffic feed: random purchases, deliveries, returns and refunds of the live shoppers. */
@RestController
@RequestMapping("/api/p1/traffic")
public class TrafficController {

    private final TrafficService traffic;

    public TrafficController(TrafficService traffic) {
        this.traffic = traffic;
    }

    /** Events newer than {@code after}. Polling also keeps the simulator awake (it idles when nobody watches). */
    @GetMapping
    public TrafficFeed feed(@RequestParam(defaultValue = "0") long after) {
        return traffic.feed(after);
    }

    @PostMapping("/pause")
    public TrafficFeed pause() {
        return traffic.pause();
    }

    @PostMapping("/resume")
    public TrafficFeed resume() {
        return traffic.resume();
    }
}
