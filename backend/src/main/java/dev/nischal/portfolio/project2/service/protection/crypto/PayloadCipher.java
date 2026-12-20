package dev.nischal.portfolio.project2.service.protection.crypto;

/**
 * Encrypts response bodies so verse text never travels or sits in the page as plain text.
 * Swap implementations without touching callers (Open/Closed, Liskov).
 */
public interface PayloadCipher {

    /** Generates a fresh random key for one page. */
    byte[] newKey();

    /** @return base64 encoded ciphertext the browser can decrypt with the same key */
    String encrypt(byte[] plaintext, byte[] key);
}
