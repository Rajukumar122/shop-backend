package com.raju.product.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public class StockRestoreRequest {

    @NotBlank(message = "Reference type is required")
    private String referenceType; // ORDER_CANCEL or ORDER_RETURN

    @NotBlank(message = "Reference ID is required")
    private String referenceId;

    @NotBlank(message = "Idempotency key is required")
    private String idempotencyKey;

    private String reason;

    @NotEmpty(message = "Items list cannot be empty")
    @Valid
    private List<RestoreLine> items;

    public String getReferenceType() {
        return referenceType;
    }

    public void setReferenceType(String referenceType) {
        this.referenceType = referenceType;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<RestoreLine> getItems() {
        return items;
    }

    public void setItems(List<RestoreLine> items) {
        this.items = items;
    }

    public static class RestoreLine {
        @NotBlank(message = "SKU is required")
        private String sku;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        private boolean restock = true;

        public String getSku() {
            return sku;
        }

        public void setSku(String sku) {
            this.sku = sku;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }

        public boolean isRestock() {
            return restock;
        }

        public void setRestock(boolean restock) {
            this.restock = restock;
        }
    }
}
