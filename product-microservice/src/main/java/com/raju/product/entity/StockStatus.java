package com.raju.product.entity;

public enum StockStatus {
    IN_STOCK,
    LOW_STOCK,
    OUT_OF_STOCK;

    public static StockStatus from(int quantity, int reorderThreshold) {
        if (quantity <= 0) {
            return OUT_OF_STOCK;
        }
        if (quantity <= Math.max(0, reorderThreshold)) {
            return LOW_STOCK;
        }
        return IN_STOCK;
    }
}
