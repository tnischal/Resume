package dev.nischal.portfolio.project2.service.protection.crypto;

import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AesGcmPayloadCipherTest {

    private final AesGcmPayloadCipher cipher = new AesGcmPayloadCipher();

    @Test
    void encryptedPayloadDecryptsBackToOriginal() throws Exception {
        byte[] key = cipher.newKey();
        String text = "{\"verse\":\"श्री राज जी\"}";

        String encoded = cipher.encrypt(text.getBytes(StandardCharsets.UTF_8), key);
        byte[] raw = Base64.getDecoder().decode(encoded);

        Cipher dec = Cipher.getInstance("AES/GCM/NoPadding");
        dec.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(128, Arrays.copyOfRange(raw, 0, 12)));
        String back = new String(dec.doFinal(Arrays.copyOfRange(raw, 12, raw.length)), StandardCharsets.UTF_8);

        assertEquals(text, back);
        assertFalse(encoded.contains("verse"));
    }
}
