package com.raju.billing.dto;

import jakarta.validation.constraints.Size;

public class CancelOrderRequest {

    @Size(max = 255, message = "Reason cannot exceed 255 characters")
    private String reason;

    private String idempotencyKey;

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
