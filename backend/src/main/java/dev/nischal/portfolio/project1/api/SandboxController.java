package dev.nischal.portfolio.project1.api;

import dev.nischal.portfolio.project1.dto.response.ResetResult;
import dev.nischal.portfolio.project1.dto.response.Scenario;
import dev.nischal.portfolio.project1.service.sandbox.SandboxService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Demo sandbox: reset all data, list the one-click scenarios. */
@RestController
@RequestMapping("/api/p1")
public class SandboxController {

    private final SandboxService sandbox;

    public SandboxController(SandboxService sandbox) {
        this.sandbox = sandbox;
    }

    @PostMapping("/admin/sandbox/reset")
    public ResetResult reset() {
        return sandbox.reset();
    }

    @GetMapping("/scenarios")
    public List<Scenario> scenarios() {
        return sandbox.scenarios();
    }
}
