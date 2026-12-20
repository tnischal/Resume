package dev.nischal.portfolio.project2.api.guard;

import dev.nischal.portfolio.project2.service.protection.ratelimit.RateLimiter;
import dev.nischal.portfolio.project2.api.ReaderSessionController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URI;

/**
 * Guards the JSON API: only same-origin XHR calls from a page that started a session,
 * and only at a human reading pace.
 */
@Component
public class ApiGuardInterceptor implements HandlerInterceptor {

    public static final String CLIENT_HEADER = "X-Tartam-Client";
    public static final String CLIENT_HEADER_VALUE = "reader";

    private final RateLimiter rateLimiter;

    public ApiGuardInterceptor(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!CLIENT_HEADER_VALUE.equals(request.getHeader(CLIENT_HEADER))
                || !"same-origin".equals(headerOr(request, "Sec-Fetch-Site", "same-origin"))
                || !sameOrigin(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        HttpSession session = request.getSession(false);
        if (session == null && ReaderSessionController.PATH.equals(request.getRequestURI())) {
            // The one endpoint that may start a session. It is still same-origin only and rate-limited per IP.
            return rateLimiter.tryAcquire("ip:" + ClientIdentity.clientIp(request)) || tooMany(response);
        }
        if (session == null) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        String ip = ClientIdentity.clientIp(request);
        if (!rateLimiter.tryAcquire("ip:" + ip) || !rateLimiter.tryAcquire("session:" + session.getId())) {
            response.sendError(429);
            return false;
        }
        return true;
    }

    private static boolean tooMany(HttpServletResponse response) throws java.io.IOException {
        response.sendError(429);
        return false;
    }

    private static String headerOr(HttpServletRequest request, String name, String fallback) {
        String value = request.getHeader(name);
        return value == null ? fallback : value;
    }

    /** The Referer (always sent by our own fetch calls) must point at this host. */
    private static boolean sameOrigin(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null) {
            return false;
        }
        try {
            String refererHost = URI.create(referer).getHost();
            return refererHost != null && refererHost.equalsIgnoreCase(request.getServerName());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
