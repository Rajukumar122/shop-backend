package com.raju.billing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderHistoryDTO {

    private Long orderId;
    private BigDecimal totalAmount;
    private LocalDateTime orderDate;
    private String status;

    public OrderHistoryDTO(Long orderId, BigDecimal totalAmount, LocalDateTime orderDate) {
        this(orderId, totalAmount, orderDate, "CONFIRMED");
    }

    public OrderHistoryDTO(Long orderId, BigDecimal totalAmount, LocalDateTime orderDate, String status) {
        this.orderId = orderId;
        this.totalAmount = totalAmount;
        this.orderDate = orderDate;
        this.status = status;
    }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
