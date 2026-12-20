package dev.nischal.portfolio.project2.api;

import dev.nischal.portfolio.project2.dto.PageKeyDto;
import dev.nischal.portfolio.project2.service.protection.key.PageKeyService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Starts the visitor's session and hands the React app a fresh, short-lived page key.
 * (In V1 the key was written into the server-rendered HTML; the SPA fetches it instead.)
 * The app calls this again when a key expires or has served its maximum number of requests.
 */
@RestController
@RequestMapping("/api/p2")
public class ReaderSessionController {

    public static final String PATH = "/api/p2/session";

    private final PageKeyService pageKeyService;

    public ReaderSessionController(PageKeyService pageKeyService) {
        this.pageKeyService = pageKeyService;
    }

    @GetMapping("/session")
    public PageKeyDto session(HttpServletRequest request) {
        return pageKeyService.issue(request.getSession(true));
    }
}
