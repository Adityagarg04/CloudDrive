package com.clouddrive.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * GlobalExceptionHandler — Central error response formatter.
 *
 * @RestControllerAdvice intercepts ALL exceptions thrown by any
 * @RestController in the application and converts them into consistent
 * JSON error responses.
 *
 * Without this, Spring Boot returns its default white-label error page
 * or inconsistently structured responses depending on the exception type.
 *
 * -------------------------------------------------------------------
 * Consistent JSON Error Format
 * -------------------------------------------------------------------
 * Every error response from CloudDrive has the same shape:
 *
 *   {
 *     "status":    400,
 *     "error":     "Bad Request",
 *     "message":   "Human-readable description",
 *     "timestamp": "2026-09-01T10:15:30Z"
 *   }
 *
 * Validation errors (400) additionally include a field-level breakdown:
 *
 *   {
 *     "status":  400,
 *     "error":   "Validation Failed",
 *     "message": "One or more fields are invalid",
 *     "errors":  { "email": "Please provide a valid email address",
 *                  "password": "Password must be at least 8 characters" },
 *     "timestamp": "..."
 *   }
 *
 * -------------------------------------------------------------------
 * Exception Hierarchy Handled
 * -------------------------------------------------------------------
 *   MethodArgumentNotValidException → 400  (Bean Validation failure)
 *   InvalidCredentialsException     → 401  (Wrong email or password)
 *   RuntimeException                → 400  (Business rule violation)
 *   Exception                       → 500  (Unexpected / unknown error)
 *
 * The handlers are ordered most-specific to least-specific.
 * Spring always picks the most specific matching handler.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // -------------------------------------------------------------------
    // 400 Bad Request — Validation failure (@Valid on request body)
    // -------------------------------------------------------------------

    /**
     * Handles Bean Validation failures from @Valid @RequestBody.
     *
     * Triggered when a request body fails field-level validation constraints
     * such as @NotBlank, @Email, or @Size.
     *
     * Returns a map of { fieldName: errorMessage } pairs so the frontend
     * can highlight the exact fields that failed.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleValidationException(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        log.debug("Validation failed: {}", fieldErrors);

        return buildError(
                HttpStatus.BAD_REQUEST.value(),
                "Validation Failed",
                "One or more fields are invalid",
                fieldErrors
        );
    }

    // -------------------------------------------------------------------
    // 401 Unauthorized — Wrong email or password
    // -------------------------------------------------------------------

    /**
     * Handles invalid login credentials.
     *
     * Returns 401 Unauthorized with a deliberately vague message.
     * We never reveal whether it was the email or the password that was wrong
     * — this prevents user enumeration attacks where an attacker tests
     * whether a given email is registered by observing the error message.
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Map<String, Object> handleInvalidCredentials(InvalidCredentialsException ex) {
        log.debug("Authentication failed: {}", ex.getMessage());
        return buildError(HttpStatus.UNAUTHORIZED.value(), "Unauthorized", ex.getMessage(), null);
    }

    // -------------------------------------------------------------------
    // 400 Bad Request — Business rule violations
    // -------------------------------------------------------------------

    /**
     * Handles all other RuntimeExceptions — typically business logic errors
     * such as "Email already registered" during registration.
     *
     * NOTE: This handler is less specific than InvalidCredentialsException,
     * so Spring picks that handler first for 401 cases. This handler
     * only fires for RuntimeExceptions that are NOT InvalidCredentialsException.
     */
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleRuntimeException(RuntimeException ex) {
        log.warn("Business rule violation: {}", ex.getMessage());
        return buildError(HttpStatus.BAD_REQUEST.value(), "Bad Request", ex.getMessage(), null);
    }

    // -------------------------------------------------------------------
    // 500 Internal Server Error — Unexpected failures
    // -------------------------------------------------------------------

    /**
     * Catch-all handler for any exception not caught by a more specific handler.
     *
     * Logs the full stack trace internally (for debugging) but returns only a
     * generic message to the client — never expose internal error details
     * such as stack traces, SQL queries, or server paths in production.
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Map<String, Object> handleGenericException(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return buildError(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal Server Error",
                "An unexpected error occurred. Please try again later.",
                null
        );
    }

    // -------------------------------------------------------------------
    // Private helper
    // -------------------------------------------------------------------

    /**
     * Builds the consistent error response map.
     *
     * @param status  HTTP status code (e.g., 400, 401, 500)
     * @param error   Short error label (e.g., "Bad Request")
     * @param message Human-readable description returned to the client
     * @param extra   Optional extra data (e.g., field-level validation errors); may be null
     * @return a Map that Spring serialises to a JSON response body
     */
    private Map<String, Object> buildError(int status, String error, String message, Object extra) {
        Map<String, Object> body = new HashMap<>();
        body.put("status",    status);
        body.put("error",     error);
        body.put("message",   message);
        body.put("timestamp", Instant.now().toString());
        if (extra != null) {
            body.put("errors", extra);
        }
        return body;
    }
}
