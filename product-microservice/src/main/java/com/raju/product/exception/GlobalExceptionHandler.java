package com.raju.product.exception;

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

import com.raju.product.dto.MainProductResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<MainProductResponse> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
            .map(e -> e.getField() + ": " + e.getDefaultMessage())
            .collect(Collectors.joining("; "));
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION-ERR", msg.isBlank() ? "Invalid request payload" : msg, null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<MainProductResponse> handleBadRequest(IllegalArgumentException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "INVALID-REQUEST", ex.getMessage(), null);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<MainProductResponse> handleNotFound(ResourceNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, "NOT-FOUND", ex.getMessage(), null);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<MainProductResponse> handleForbidden(ForbiddenException ex) {
        return buildError(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage(), null);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<MainProductResponse> handleInsufficientStock(InsufficientStockException ex) {
        Map<String, Object> data = new HashMap<>();
        data.put("shortages", ex.getShortages());
        return buildError(HttpStatus.CONFLICT, "INSUFFICIENT-STOCK", ex.getMessage(), data);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<MainProductResponse> handleGeneric(Exception ex) {
        log.error("Unhandled exception in product-microservice", ex);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL-ERROR", "An unexpected error occurred.", null);
    }

    private ResponseEntity<MainProductResponse> buildError(HttpStatus status, String code, String message, Map<String, Object> data) {
        MainProductResponse response = new MainProductResponse();
        Map<String, Object> meta = new HashMap<>();
        meta.put("ERR-CODE", code);
        meta.put("MESSAGE", message);
        response.setMetaData(meta);
        if (data != null) {
            response.setData(data);
        }
        return ResponseEntity.status(status).body(response);
    }
}
