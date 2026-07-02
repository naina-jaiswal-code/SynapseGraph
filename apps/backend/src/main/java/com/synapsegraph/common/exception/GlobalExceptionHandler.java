package com.synapsegraph.common.exception;

import com.synapsegraph.common.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String ERROR_TYPE_BASE = "https://synapsegraph.com/errors/";
    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEntityNotFound(
            EntityNotFoundException ex, HttpServletRequest request) {
        log.warn("Entity not found: {}", ex.getMessage());
        ErrorResponse response = buildErrorResponse(
            ERROR_TYPE_BASE + "entity-not-found",
            "Entity Not Found",
            HttpStatus.NOT_FOUND,
            ex.getMessage(),
            request
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException ex, HttpServletRequest request) {
        log.warn("Business exception: {}", ex.getMessage());
        ErrorResponse response = buildErrorResponse(
            ERROR_TYPE_BASE + "business-rule-violation",
            "Business Rule Violation",
            HttpStatus.BAD_REQUEST,
            ex.getMessage(),
            request
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        log.warn("Validation error: {}", ex.getMessage());
        List<ErrorResponse.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> new ErrorResponse.FieldError(error.getField(), error.getDefaultMessage()))
            .toList();
        ErrorResponse response = buildErrorResponse(
            ERROR_TYPE_BASE + "validation",
            "Validation Failed",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "The request body contains validation errors",
            request,
            fieldErrors
        );
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        log.warn("Constraint violation: {}", ex.getMessage());
        List<ErrorResponse.FieldError> fieldErrors = ex.getConstraintViolations().stream()
            .map(violation -> new ErrorResponse.FieldError(
                violation.getPropertyPath().toString(),
                violation.getMessage()
            ))
            .toList();
        ErrorResponse response = buildErrorResponse(
            ERROR_TYPE_BASE + "validation",
            "Validation Failed",
            HttpStatus.UNPROCESSABLE_ENTITY,
            "Request constraints violated",
            request,
            fieldErrors
        );
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Access denied: {}", ex.getMessage());
        ErrorResponse response = buildErrorResponse(
            ERROR_TYPE_BASE + "access-denied",
            "Access Denied",
            HttpStatus.FORBIDDEN,
            "You do not have permission to perform this action",
            request
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex, HttpServletRequest request) {
        log.error("Unexpected error: ", ex);
        ErrorResponse response = buildErrorResponse(
            ERROR_TYPE_BASE + "internal-error",
            "Internal Server Error",
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred",
            request
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    private ErrorResponse buildErrorResponse(
            String type, String title, HttpStatus status, String detail,
            HttpServletRequest request) {
        return buildErrorResponse(type, title, status, detail, request, null);
    }

    private ErrorResponse buildErrorResponse(
            String type, String title, HttpStatus status, String detail,
            HttpServletRequest request, List<ErrorResponse.FieldError> errors) {
        return new ErrorResponse(
            type,
            title,
            status.value(),
            detail,
            request.getRequestURI(),
            DateTimeFormatter.ISO_INSTANT.format(Instant.now()),
            request.getHeader(CORRELATION_ID_HEADER),
            errors
        );
    }
}
