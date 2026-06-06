package com.itam.itam.common.error;

import com.itam.itam.auth.AuthenticationFailedException;
import com.itam.itam.common.response.ApiResponse;
import com.itam.itam.common.tenant.TenantIsolationException;
import com.itam.itam.common.tenant.TenantRequiredException;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Converts application exceptions and validation errors into consistent API
 * responses.
 */
@RestControllerAdvice
public class RestExceptionHandler {

    /** Handles missing resources with a 404 response. */
    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<ApiResponse<Void>> handleNotFound(final ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(ex.getMessage()));
    }

    /** Handles uniqueness and business-rule conflicts with a 409 response. */
    @ExceptionHandler(ConflictException.class)
    ResponseEntity<ApiResponse<Void>> handleConflict(final ConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(ex.getMessage()));
    }

    /** Handles failed credential and token authentication with a 401 response. */
    @ExceptionHandler(AuthenticationFailedException.class)
    ResponseEntity<ApiResponse<Void>> handleAuthenticationFailed(
            final AuthenticationFailedException ex
    ) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /**
     * Handles database-enforced uniqueness and exclusion constraints with a 409
     * response.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolation(
            final DataIntegrityViolationException ex
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("Request conflicts with existing data"));
    }

    /** Handles invalid request input that is not covered by bean validation. */
    @ExceptionHandler(BadRequestException.class)
    ResponseEntity<ApiResponse<Void>> handleBadRequest(final BadRequestException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /** Handles requests sent with the wrong content type. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiResponse<Void>> handleUnsupportedMediaType(
            final HttpMediaTypeNotSupportedException ex
    ) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ApiResponse.error("Unsupported content type: " + ex.getContentType()));
    }

    /** Handles requests that need a tenant but did not provide one. */
    @ExceptionHandler(TenantRequiredException.class)
    ResponseEntity<ApiResponse<Void>> handleTenantRequired(final TenantRequiredException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /** Handles cross-tenant load or save attempts with a 403 response. */
    @ExceptionHandler(TenantIsolationException.class)
    ResponseEntity<ApiResponse<Void>> handleTenantIsolation(final TenantIsolationException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(ex.getMessage()));
    }

    /** Handles service-layer authorization denials with a 403 response. */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiResponse<Void>> handleAccessDenied(final AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(ex.getMessage()));
    }

    /** Handles Jakarta Bean Validation failures with field-level details. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(
            final MethodArgumentNotValidException ex
    ) {
        final Map<String, String> fields = ex.getBindingResult().getFieldErrors().stream().collect(
                Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage(),
                        (first, second) -> first
                )
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Validation failed", fields));
    }
}
