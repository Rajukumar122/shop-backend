package com.raju.billing.exception;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.raju.billing.dto.MainBillingResponse;

@RestControllerAdvice
public class BillingExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(BillingExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<MainBillingResponse> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
            .map(e -> e.getField() + ": " + e.getDefaultMessage())
            .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, "VALIDATION-ERR", msg.isBlank() ? "Invalid request payload" : msg);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<MainBillingResponse> handleBadRequest(IllegalArgumentException ex) {
        return build(HttpStatus.BAD_REQUEST, "INVALID-REQUEST", ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<MainBillingResponse> handleConflict(IllegalStateException ex) {
        return build(HttpStatus.CONFLICT, "INVALID-STATE", ex.getMessage());
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<MainBillingResponse> handleInsufficientStock(InsufficientStockException ex) {
        return build(HttpStatus.CONFLICT, "INSUFFICIENT-STOCK", ex.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<MainBillingResponse> handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "NOT-FOUND", ex.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<MainBillingResponse> handleForbidden(ForbiddenException ex) {
        return build(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<MainBillingResponse> handleGeneric(Exception ex) {
        log.error("Unhandled exception in billing-microservice", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL-ERROR", "An unexpected billing error occurred.");
    }

    private ResponseEntity<MainBillingResponse> build(HttpStatus status, String code, String message) {
        MainBillingResponse resp = new MainBillingResponse();
        Map<String, Object> meta = new HashMap<>();
        meta.put("ERR-CODE", code);
        meta.put("MESSAGE", message);
        resp.setMetaData(meta);
        return ResponseEntity.status(status).body(resp);
    }
}
