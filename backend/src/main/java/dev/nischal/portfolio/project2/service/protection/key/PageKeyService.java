package dev.nischal.portfolio.project2.service.protection.key;

import dev.nischal.portfolio.project2.dto.PageKeyDto;
import jakarta.servlet.http.HttpSession;

import java.util.Optional;

/**
 * Issues short-lived, per-page decryption keys bound to the visitor's session.
 * Content can only be requested with a nonce that this session received from a real page view.
 */
public interface PageKeyService {

    PageKeyDto issue(HttpSession session);

    /** Returns the key for the nonce if it belongs to this session, is not expired and not over-used. */
    Optional<byte[]> consume(HttpSession session, String nonce);
}
