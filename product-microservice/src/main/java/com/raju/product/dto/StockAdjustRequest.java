package com.raju.product.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class StockAdjustRequest {

    @NotBlank(message = "SKU is required")
    private String sku;

    private Integer delta;

    @Min(value = 0, message = "New quantity cannot be negative")
    private Integer newQuantity;

    @Min(value = 0, message = "Reorder threshold cannot be negative")
    private Integer reorderThreshold;

    @NotBlank(message = "Reason is required for manual stock adjustments")
    @Size(max = 255, message = "Reason cannot exceed 255 characters")
    private String reason;

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getDelta() {
        return delta;
    }

    public void setDelta(Integer delta) {
        this.delta = delta;
    }

    public Integer getNewQuantity() {
        return newQuantity;
    }

    public void setNewQuantity(Integer newQuantity) {
        this.newQuantity = newQuantity;
    }

    public Integer getReorderThreshold() {
        return reorderThreshold;
    }

    public void setReorderThreshold(Integer reorderThreshold) {
        this.reorderThreshold = reorderThreshold;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
