package dev.nischal.portfolio.project2.dto;

/** Encrypted response body: base64( iv || AES-GCM ciphertext ). The browser decrypts and draws it. */
public record ProtectedPayload(String p) {
}
