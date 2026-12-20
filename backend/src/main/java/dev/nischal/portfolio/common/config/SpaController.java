package dev.nischal.portfolio.common.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the React app for client-side routes (e.g. /projects/support-agent) when built into /static. */
@Controller
public class SpaController {
    @GetMapping({"/", "/projects", "/projects/{slug}"})
    public String index() {
        return "forward:/index.html";
    }
}
