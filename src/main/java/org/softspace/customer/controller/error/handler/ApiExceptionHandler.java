package org.softspace.customer.controller.error.handler;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.softspace.customer.client.exception.CustomerTypeTransferException;
import org.softspace.customer.client.exception.ExternalUserProfileNotFoundException;
import org.softspace.customer.client.exception.UserProfileInteractionException;
import org.softspace.customer.client.exception.UserProfileServiceUnavailableException;
import org.softspace.customer.dto.error.ErrorResponse;
import org.softspace.customer.exception.CustomerNotArchivedException;
import org.softspace.customer.exception.CustomerNotFoundException;
import org.softspace.customer.exception.ValidationException;
import org.softspace.customer.exception.error.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class ApiExceptionHandler {

    private final Tracer tracer;

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<ErrorResponse> customerNotFoundException(CustomerNotFoundException ex, HttpServletRequest request) {
        String message = "Customer not found.";
        Instant timestamp = Instant.now();
        log.warn(message, ex);
        ErrorResponse errorResponse = new ErrorResponse(
                ex.getErrorCode().name(),
                message,
                ex.getDetails(),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> methodWebExchangeBindException(HttpMessageNotReadableException ex, HttpServletRequest request) {
        Instant timestamp = Instant.now();
        Throwable cause = ex.getMostSpecificCause();
        switch (cause) {
            case InvalidFormatException exception -> {
                String message = exception.getMessage() != null ? exception.getMessage() : "Invalid format of field.";
                log.warn(message, ex);

                ErrorResponse errorResponse = new ErrorResponse(
                        ErrorCode.FIELD_INVALID.name(),
                        message,
                        Map.of("fieldName", exception.getPath().getFirst().getFieldName(),
                                "value", exception.getValue()),
                        request.getRequestURI(),
                        timestamp,
                        getTraceId()
                );
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }

            case UnrecognizedPropertyException exception -> {
                String message = exception.getMessage() != null ? exception.getMessage() : "Unrecognized property of field.";
                log.warn(message, ex);

                ErrorResponse errorResponse = new ErrorResponse(
                        ErrorCode.FIELD_NOT_ALLOWED.name(),
                        message,
                        Map.of("fieldName", exception.getPropertyName()),
                        request.getRequestURI(),
                        timestamp,
                        getTraceId()
                );
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }


            default -> {
                String message = ex.getMessage() != null ? ex.getMessage() : "Invalid JSON.";
                log.warn(message, ex);
                ErrorResponse errorResponse = new ErrorResponse(
                        ErrorCode.VALIDATION_ERROR.name(),
                        message,
                        Map.of(),
                        request.getRequestURI(),
                        timestamp,
                        getTraceId()
                );
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> methodArgumentNotValidException(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = "Validation error.";
        Instant timestamp = Instant.now();
        Map<String, Object> details = new HashMap<>();
        log.warn(message, ex);
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            details.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        ErrorResponse errorResponse = new ErrorResponse(
                ErrorCode.VALIDATION_ERROR.name(),
                message,
                details,
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> typeMismatchException(MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
        String message = StringUtils.isBlank(exception.getMessage()) ? "Type mismatch error" : exception.getMessage();
        Instant timestamp = Instant.now();
        log.warn(message);
        ErrorResponse errorResponse = new ErrorResponse(
                ErrorCode.TYPE_MISMATCH_ERROR.name(),
                message,
                Map.of(
                        "fieldName", exception.getName(),
                        "value", exception.getValue()
                ),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> validationException(ValidationException ex, HttpServletRequest request) {
        String message = ex.getMessage() == null ? "Validation error." : ex.getMessage();
        Instant timestamp = Instant.now();
        log.warn(message, ex);
        ErrorResponse errorResponse = new ErrorResponse(
                ex.getErrorCode().name(),
                message,
                ex.getDetails(),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    @ExceptionHandler(CustomerNotArchivedException.class)
    public ResponseEntity<ErrorResponse> customerNotArchivedException(CustomerNotArchivedException ex, HttpServletRequest request) {
        String message = ex.getMessage() == null ? "Customer exists, but not archived" : ex.getMessage();
        Instant timestamp = Instant.now();
        log.warn(message, ex);
        ErrorResponse errorResponse = new ErrorResponse(
                ex.getErrorCode().name(),
                message,
                ex.getDetails(),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> internalException(RuntimeException ex, HttpServletRequest request) {
        String message = "Unexpected error.";
        Instant timestamp = Instant.now();
        log.error(message, ex);
        ErrorResponse errorResponse = new ErrorResponse(
                ErrorCode.INTERNAL_ERROR.name(),
                message,
                Map.of(),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    // ---- Client Exceptions ----

    @ExceptionHandler(ExternalUserProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> userProfileNotFoundException(ExternalUserProfileNotFoundException ex, HttpServletRequest request) {
        String message = ex.getMessage() == null ? "User profile not found" : ex.getMessage();
        Instant timestamp = Instant.now();
        log.warn(message, ex);
        ErrorResponse errorResponse = new ErrorResponse(
                ex.getErrorCode().name(),
                message,
                ex.getDetails(),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    @ExceptionHandler(UserProfileServiceUnavailableException.class)
    public ResponseEntity<ErrorResponse> userProfileServiceUnavailableException(UserProfileServiceUnavailableException ex, HttpServletRequest request) {
        String message = ex.getMessage() == null ? "User profile service unavailable" : ex.getMessage();
        Instant timestamp = Instant.now();
        log.warn(message, ex);
        ErrorResponse errorResponse = new ErrorResponse(
                ex.getErrorCode().name(),
                message,
                ex.getDetails(),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(errorResponse);
    }

    @ExceptionHandler(UserProfileInteractionException.class)
    public ResponseEntity<ErrorResponse> userProfileInteractionException(UserProfileInteractionException ex, HttpServletRequest request) {
        String message = ex.getMessage() == null ? "User profile service interaction exception" : ex.getMessage();
        Instant timestamp = Instant.now();
        log.warn(message, ex);
        ErrorResponse errorResponse = new ErrorResponse(
                ex.getErrorCode().name(),
                message,
                ex.getDetails(),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    @ExceptionHandler(CustomerTypeTransferException.class)
    public ResponseEntity<ErrorResponse> customerTypeTransferException(CustomerTypeTransferException ex, HttpServletRequest request) {
        String message = ex.getMessage() == null ? "Type Customer must have user-profile guid" : ex.getMessage();
        Instant timestamp = Instant.now();
        log.warn(message, ex);
        ErrorResponse errorResponse = new ErrorResponse(
                ex.getErrorCode().name(),
                message,
                ex.getDetails(),
                request.getRequestURI(),
                timestamp,
                getTraceId()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    private String getTraceId() {
        Span span = tracer.currentSpan();
        if (span == null) {
            return null;
        }
        return span.context().traceId();
    }
}
