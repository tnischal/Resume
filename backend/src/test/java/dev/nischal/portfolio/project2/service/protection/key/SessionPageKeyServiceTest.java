package dev.nischal.portfolio.project2.service.protection.key;

import dev.nischal.portfolio.project2.config.ReaderProperties;
import dev.nischal.portfolio.project2.dto.PageKeyDto;
import dev.nischal.portfolio.project2.service.protection.crypto.AesGcmPayloadCipher;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionPageKeyServiceTest {

    @Test
    void keyWorksOnlyForTheSessionThatReceivedIt() {
        ReaderProperties properties = new ReaderProperties();
        SessionPageKeyService service = new SessionPageKeyService(new AesGcmPayloadCipher(), properties);
        MockHttpSession mine = new MockHttpSession();
        MockHttpSession other = new MockHttpSession();

        PageKeyDto key = service.issue(mine);

        assertTrue(service.consume(mine, key.nonce()).isPresent());
        assertFalse(service.consume(other, key.nonce()).isPresent());
        assertFalse(service.consume(mine, "made-up").isPresent());
    }

    @Test
    void keyStopsWorkingAfterTooManyUses() {
        ReaderProperties properties = new ReaderProperties();
        properties.getProtection().setMaxRequestsPerKey(2);
        SessionPageKeyService service = new SessionPageKeyService(new AesGcmPayloadCipher(), properties);
        MockHttpSession session = new MockHttpSession();
        PageKeyDto key = service.issue(session);

        assertTrue(service.consume(session, key.nonce()).isPresent());
        assertTrue(service.consume(session, key.nonce()).isPresent());
        assertFalse(service.consume(session, key.nonce()).isPresent());
    }
}
