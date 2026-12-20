package dev.nischal.portfolio.project2.api.guard;

import jakarta.servlet.http.HttpServletRequest;

/** Works out a stable client identifier (IP address) behind common reverse proxies. */
public final class ClientIdentity {

    private ClientIdentity() {
    }

    public static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].strip();
        }
        return request.getRemoteAddr();
    }
}
