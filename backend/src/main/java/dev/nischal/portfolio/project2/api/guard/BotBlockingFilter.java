package dev.nischal.portfolio.project2.api.guard;

import dev.nischal.portfolio.project2.config.ReaderProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Rejects requests from obvious scraping tools and headless browsers.
 * (A determined attacker can fake a user agent; this only removes the easy route.)
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class BotBlockingFilter extends OncePerRequestFilter {

    private static final Pattern BAD_AGENTS = Pattern.compile(
            "(?i)(curl|wget|python|requests|httpx|aiohttp|scrapy|java/|okhttp|go-http|node-fetch|axios|"
                    + "libwww|perl|ruby|php|postman|insomnia|httpie|headlesschrome|phantomjs|puppeteer|"
                    + "playwright|selenium|crawler|spider|scraper|bot\\b|wkhtml|htmlunit)");

    private final boolean enabled;

    public BotBlockingFilter(ReaderProperties properties) {
        this.enabled = properties.getProtection().isBlockBots();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !enabled || !ReaderPaths.isReader(uri);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String agent = request.getHeader("User-Agent");
        if (agent == null || agent.isBlank() || BAD_AGENTS.matcher(agent).find()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }
}
