package dev.nischal.portfolio.project2.api;

import dev.nischal.portfolio.common.exception.ApiError;
import dev.nischal.portfolio.project2.exception.AccessDeniedException;
import dev.nischal.portfolio.project2.exception.UnsupportedLanguageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Project 2's own errors; the common ones (400, 404, 503) are handled by the shared ApiExceptionHandler. */
@RestControllerAdvice(basePackageClasses = Project2ExceptionHandler.class)
public class Project2ExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(Project2ExceptionHandler.class);

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> badParams(Exception e) {
        return error(HttpStatus.BAD_REQUEST, "Invalid request.");
    }

    @ExceptionHandler({AccessDeniedException.class, MissingRequestHeaderException.class})
    public ResponseEntity<ApiError> denied(Exception e) {
        return error(HttpStatus.FORBIDDEN, "Page expired. Please reload.");
    }

    @ExceptionHandler(UnsupportedLanguageException.class)
    public ResponseEntity<ApiError> unsupportedLanguage(UnsupportedLanguageException e) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiError> database(DataAccessException e) {
        log.warn("Scripture database error: {}", e.toString());
        return error(HttpStatus.SERVICE_UNAVAILABLE, "The scripture database is not responding. Please try again.");
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(message));
    }
}
