package com.raju.billing.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReturnOrderRequest {

    private String idempotencyKey;

    @NotBlank(message = "Return reason is required")
    @Size(max = 255, message = "Reason cannot exceed 255 characters")
    private String reason;

    @NotEmpty(message = "At least one return item is required")
    @Valid
    private List<ReturnItemLine> items;

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public List<ReturnItemLine> getItems() { return items; }
    public void setItems(List<ReturnItemLine> items) { this.items = items; }

    public static class ReturnItemLine {
        @NotBlank(message = "SKU is required")
        private String sku;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Return quantity must be at least 1")
        private Integer quantity;

        private boolean restockable = true;

        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }

        public boolean isRestockable() { return restockable; }
        public void setRestockable(boolean restockable) { this.restockable = restockable; }
    }
}
