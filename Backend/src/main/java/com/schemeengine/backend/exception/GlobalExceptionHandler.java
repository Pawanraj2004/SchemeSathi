package com.schemeengine.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<Map<String, Object>> notFound(
            ResourceNotFoundException ex
    ) {

        return body(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<Map<String, Object>> noResourceFound(
            NoResourceFoundException ex
    ) {

        return body(HttpStatus.NOT_FOUND, "Resource not found");
    }

    @ExceptionHandler(
            org.springframework.security.authentication.BadCredentialsException.class
    )
    ResponseEntity<Map<String, Object>> badCredentials(
            org.springframework.security.authentication.BadCredentialsException ex
    ) {

        return body(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Map<String, Object>> accessDenied(
            AccessDeniedException ex
    ) {

        return body(HttpStatus.FORBIDDEN, "Forbidden");
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<Map<String, Object>> conflict(
            ConflictException ex
    ) {

        return body(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(
            org.springframework.dao.DataIntegrityViolationException.class
    )
    ResponseEntity<Map<String, Object>> dataConflict(
            org.springframework.dao.DataIntegrityViolationException ex
    ) {

        return body(
                HttpStatus.CONFLICT,
                "The requested data conflicts with an existing record"
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, Object>> badRequest(
            IllegalArgumentException ex
    ) {

        return body(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> unreadableBody(
            HttpMessageNotReadableException ex
    ) {

        return body(
                HttpStatus.BAD_REQUEST,
                "Invalid or malformed JSON request body"
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Map<String, Object>> typeMismatch(
            MethodArgumentTypeMismatchException ex
    ) {

        return body(
                HttpStatus.BAD_REQUEST,
                "Invalid value for parameter '" + ex.getName() + "'"
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<Map<String, Object>> missingParam(
            MissingServletRequestParameterException ex
    ) {

        return body(
                HttpStatus.BAD_REQUEST,
                "Missing required parameter '" + ex.getParameterName() + "'"
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<Map<String, Object>> methodNotSupported(
            HttpRequestMethodNotSupportedException ex
    ) {

        return body(
                HttpStatus.METHOD_NOT_ALLOWED,
                "HTTP method " + ex.getMethod() + " is not supported for this endpoint"
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex
    ) {

        Map<String, String> errors = new LinkedHashMap<>();

        for (FieldError error :
                ex.getBindingResult().getFieldErrors()) {

            errors.put(
                    error.getField(),
                    error.getDefaultMessage()
            );
        }

        String summary = errors.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .findFirst()
                .orElse("Validation failed");

        Map<String, Object> payload = new LinkedHashMap<>();

        payload.put("timestamp", Instant.now());
        payload.put("status", 400);
        payload.put("error", "Validation failed");
        payload.put("message", summary);
        payload.put("messages", errors);

        return ResponseEntity.badRequest().body(payload);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> unexpected(
            Exception ex
    ) {

        return body(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred"
        );
    }

    private ResponseEntity<Map<String, Object>> body(
            HttpStatus status,
            String message
    ) {

        Map<String, Object> payload = new LinkedHashMap<>();

        payload.put("timestamp", Instant.now());
        payload.put("status", status.value());
        payload.put("error", status.getReasonPhrase());
        payload.put("message", message);

        return ResponseEntity.status(status).body(payload);
    }
}