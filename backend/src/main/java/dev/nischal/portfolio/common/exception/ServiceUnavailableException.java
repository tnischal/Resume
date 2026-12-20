package dev.nischal.portfolio.common.exception;

/** Something this feature depends on (database, API key, remote service) is missing or down. Mapped to HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
