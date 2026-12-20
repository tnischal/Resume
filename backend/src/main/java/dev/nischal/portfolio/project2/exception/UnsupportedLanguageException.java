package dev.nischal.portfolio.project2.exception;

/** No neural voice for this language (the browser then reads it with the device's own voice). */
public class UnsupportedLanguageException extends RuntimeException {
    public UnsupportedLanguageException(String message) {
        super(message);
    }
}
