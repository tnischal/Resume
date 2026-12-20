package dev.nischal.portfolio.common.exception;

/** The request is well-formed but breaks a business rule (e.g. acting on a closed ticket). Mapped to HTTP 409. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
