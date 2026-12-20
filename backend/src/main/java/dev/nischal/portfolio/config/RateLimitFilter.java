package dev.nischal.portfolio.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-window rate limit per visitor IP on the chat endpoints, so a public playground
 * can't be abused (and can't run up an LLM bill). In production: API Gateway / WAF or Redis.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final int perMinute;
    private final Map<String, long[]> windows = new ConcurrentHashMap<>();

    public RateLimitFilter(@Value("${app.rate-limit.chat-per-minute}") int perMinute) {
        this.perMinute = perMinute;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/p1/chat");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String fwd = req.getHeader("X-Forwarded-For");
        String ip = fwd != null ? fwd.split(",")[0].trim() : req.getRemoteAddr();
        long minute = System.currentTimeMillis() / 60_000;
        long[] w = windows.compute(ip, (k, v) -> v == null || v[0] != minute ? new long[]{minute, 1} : new long[]{minute, v[1] + 1});
        if (windows.size() > 10_000) windows.clear();
        if (w[1] > perMinute) {
            res.setStatus(429);
            res.setContentType("application/json");
            res.getWriter().write("{\"error\":\"Too many messages. Please wait a minute.\"}");
            return;
        }
        chain.doFilter(req, res);
    }
}
