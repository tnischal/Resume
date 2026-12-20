package dev.nischal.portfolio.project2.dto;

/** A short-lived key handed to one rendered page: {@code nonce} identifies it, {@code key} decrypts content. */
public record PageKeyDto(String nonce, String key) {
}
