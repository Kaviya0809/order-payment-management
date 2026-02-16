package com.example.orderpayment.common.api;

import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestControllerAdvice
@Order(-2)
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleValidation(
            MethodArgumentNotValidException ex, ServerWebExchange exchange) {

        Map<String, Object> fieldErrors = new HashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fe.getField(), fe.getDefaultMessage());
        }

        ErrorResponse body =
                new ErrorResponse(
                        Instant.now(),
                        exchange.getRequest().getPath().value(),
                        DomainErrorCode.VALIDATION_ERROR,
                        "Validation failed",
                        Map.of("fieldErrors", fieldErrors));

        return Mono.just(ResponseEntity.badRequest().body(body));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleConstraintViolation(
            ConstraintViolationException ex, ServerWebExchange exchange) {
        ErrorResponse body =
                new ErrorResponse(
                        Instant.now(),
                        exchange.getRequest().getPath().value(),
                        DomainErrorCode.VIOLATION_ERROR,
                        "Constraint violation",
                        Map.of("violations", ex.getConstraintViolations()));
        return Mono.just(ResponseEntity.badRequest().body(body));
    }

    @ExceptionHandler(NotFoundException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleNotFound(
            NotFoundException ex, ServerWebExchange exchange) {
        ErrorResponse body =
                new ErrorResponse(
                        Instant.now(),
                        exchange.getRequest().getPath().value(),
                        ex.getCode(),
                        ex.getMessage(),
                        Map.of());
        return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND).body(body));
    }

    @ExceptionHandler(InvalidStateException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleInvalidState(
            InvalidStateException ex, ServerWebExchange exchange) {
        ErrorResponse body =
                new ErrorResponse(
                        Instant.now(),
                        exchange.getRequest().getPath().value(),
                        ex.getCode(),
                        ex.getMessage(),
                        Map.of());
        return Mono.just(
                ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(body));
    }

    @ExceptionHandler(ConflictException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleConflict(
            ConflictException ex, ServerWebExchange exchange) {
        ErrorResponse body =
                new ErrorResponse(
                        Instant.now(),
                        exchange.getRequest().getPath().value(),
                        ex.getCode(),
                        ex.getMessage(),
                        Map.of());
        return Mono.just(ResponseEntity.status(HttpStatus.CONFLICT).body(body));
    }

    @ExceptionHandler(Throwable.class)
    public Mono<ResponseEntity<ErrorResponse>> handleGeneric(
            Throwable ex, ServerWebExchange exchange) {
        ErrorResponse body =
                new ErrorResponse(
                        Instant.now(),
                        exchange.getRequest().getPath().value(),
                        DomainErrorCode.PROVIDER_ERROR,
                        ex.getMessage(),
                        Map.of());
        return Mono.just(
                ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body));
    }
}