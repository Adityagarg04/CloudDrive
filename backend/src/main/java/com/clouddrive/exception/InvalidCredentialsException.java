package com.clouddrive.exception;

/**
 * InvalidCredentialsException — Thrown when login credentials are wrong.
 *
 * WHY A CUSTOM EXCEPTION (not Spring Security's BadCredentialsException)?
 * -----------------------------------------------------------------------
 * Spring Security's BadCredentialsException extends AuthenticationException,
 * which is caught by the ExceptionTranslationFilter in the security filter
 * chain BEFORE @RestControllerAdvice gets a chance to format the response.
 * This produces an inconsistent error format compared to other API errors.
 *
 * By using a plain RuntimeException subclass, the exception propagates
 * to GlobalExceptionHandler via Spring MVC's normal exception handling,
 * which ensures a consistent JSON error response every time.
 *
 * USAGE (in AuthService):
 *   throw new InvalidCredentialsException("Invalid email or password");
 *   → GlobalExceptionHandler returns 401 Unauthorized JSON response
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
