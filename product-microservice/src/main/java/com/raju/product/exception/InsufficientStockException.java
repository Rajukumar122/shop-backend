package com.raju.product.exception;

import java.util.List;
import java.util.Map;

public class InsufficientStockException extends RuntimeException {
    private final List<Map<String, Object>> shortages;

    public InsufficientStockException(String message, List<Map<String, Object>> shortages) {
        super(message);
        this.shortages = shortages;
    }

    public List<Map<String, Object>> getShortages() {
        return shortages;
    }
}
