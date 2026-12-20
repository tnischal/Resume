package dev.nischal.portfolio.project1.api;

import dev.nischal.portfolio.project1.dto.response.Dashboard;
import dev.nischal.portfolio.project1.dto.response.PlaygroundMeta;
import dev.nischal.portfolio.project1.entity.AuditLog;
import dev.nischal.portfolio.project1.entity.Notification;
import dev.nischal.portfolio.project1.service.ops.OpsQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Manager / Engineering and Fraud panels, plus static playground facts. */
@RestController
@RequestMapping("/api/p1")
public class OpsController {

    private final OpsQueryService ops;

    public OpsController(OpsQueryService ops) {
        this.ops = ops;
    }

    @GetMapping("/notifications")
    public List<Notification> notifications() {
        return ops.notifications();
    }

    @GetMapping("/audit")
    public List<AuditLog> audit() {
        return ops.audit();
    }

    @GetMapping("/dashboard")
    public Dashboard dashboard() {
        return ops.dashboard();
    }

    @GetMapping("/meta")
    public PlaygroundMeta meta() {
        return ops.meta();
    }
}
