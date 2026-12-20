package dev.nischal.portfolio.project2.service.protection.key;

import dev.nischal.portfolio.project2.config.ReaderProperties;
import dev.nischal.portfolio.project2.dto.PageKeyDto;
import dev.nischal.portfolio.project2.service.protection.crypto.PayloadCipher;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Stores issued page keys in the HTTP session (no shared state, works on a single free instance).
 */
@Service
public class SessionPageKeyService implements PageKeyService {

    static final String SESSION_ATTRIBUTE = "tartam.pageKeys";

    private final PayloadCipher cipher;
    private final ReaderProperties.Protection settings;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public SessionPageKeyService(PayloadCipher cipher, ReaderProperties properties) {
        this(cipher, properties, Clock.systemUTC());
    }

    SessionPageKeyService(PayloadCipher cipher, ReaderProperties properties, Clock clock) {
        this.cipher = cipher;
        this.settings = properties.getProtection();
        this.clock = clock;
    }

    @Override
    public PageKeyDto issue(HttpSession session) {
        byte[] key = cipher.newKey();
        byte[] nonceBytes = new byte[18];
        random.nextBytes(nonceBytes);
        String nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(nonceBytes);
        long expiresAt = clock.millis() + settings.getPageKeyTtlMinutes() * 60_000L;

        synchronized (session) {
            Map<String, IssuedKey> keys = keys(session);
            keys.put(nonce, new IssuedKey(key, expiresAt));
            while (keys.size() > settings.getMaxKeysPerSession()) {
                Iterator<String> oldest = keys.keySet().iterator();
                oldest.next();
                oldest.remove();
            }
            session.setAttribute(SESSION_ATTRIBUTE, keys);
        }
        return new PageKeyDto(nonce, Base64.getEncoder().encodeToString(key));
    }

    @Override
    public Optional<byte[]> consume(HttpSession session, String nonce) {
        if (session == null || nonce == null || nonce.isBlank()) {
            return Optional.empty();
        }
        synchronized (session) {
            Map<String, IssuedKey> keys = keys(session);
            IssuedKey issued = keys.get(nonce);
            if (issued == null) {
                return Optional.empty();
            }
            if (issued.expiresAt < clock.millis() || issued.uses >= settings.getMaxRequestsPerKey()) {
                keys.remove(nonce);
                session.setAttribute(SESSION_ATTRIBUTE, keys);
                return Optional.empty();
            }
            issued.uses++;
            session.setAttribute(SESSION_ATTRIBUTE, keys);
            return Optional.of(issued.key.clone());
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, IssuedKey> keys(HttpSession session) {
        Object existing = session.getAttribute(SESSION_ATTRIBUTE);
        if (existing instanceof Map<?, ?> map) {
            return (Map<String, IssuedKey>) map;
        }
        return new LinkedHashMap<>();
    }

    static final class IssuedKey implements java.io.Serializable {
        private final byte[] key;
        private final long expiresAt;
        private int uses;

        IssuedKey(byte[] key, long expiresAt) {
            this.key = key;
            this.expiresAt = expiresAt;
        }
    }
}
