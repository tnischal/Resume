package dev.nischal.portfolio.project2.service.protection;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import dev.nischal.portfolio.project2.dto.ProtectedPayload;
import dev.nischal.portfolio.project2.exception.AccessDeniedException;
import dev.nischal.portfolio.project2.service.protection.crypto.PayloadCipher;
import dev.nischal.portfolio.project2.service.protection.key.PageKeyService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

/**
 * Turns any response object into an encrypted payload that only the page holding the matching key can read.
 */
@Service
public class ProtectedContentService {

    private final PageKeyService pageKeyService;
    private final PayloadCipher cipher;
    private final JsonMapper objectMapper;

    public ProtectedContentService(PageKeyService pageKeyService, PayloadCipher cipher, JsonMapper objectMapper) {
        this.pageKeyService = pageKeyService;
        this.cipher = cipher;
        this.objectMapper = objectMapper;
    }

    public ProtectedPayload protect(Object body, HttpSession session, String nonce) {
        byte[] key = pageKeyService.consume(session, nonce)
                .orElseThrow(() -> new AccessDeniedException("Page expired. Please reload."));
        try {
            byte[] json = objectMapper.writeValueAsString(body).getBytes(StandardCharsets.UTF_8);
            return new ProtectedPayload(cipher.encrypt(json, key));
        } catch (JacksonException e) {
            throw new IllegalStateException("Could not serialise response", e);
        }
    }
}
