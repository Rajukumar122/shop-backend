package com.raju.billing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderHeaderDTO {
    private String name;
    private String phoneNo;
    private LocalDateTime createdAt;
    private BigDecimal cash;
    private BigDecimal online;
    private String paymentMode;
    private Long orderId;
    private Long cartId;
    private String status;
    private String customerAddress;
    private String billedBy;

    public OrderHeaderDTO(String name, String phoneNo, LocalDateTime createdAt,
                          BigDecimal cash, BigDecimal online, String paymentMode,
                          Long orderId, Long cartId) {
        this(name, phoneNo, createdAt, cash, online, paymentMode, orderId, cartId, "CONFIRMED");
    }

    public OrderHeaderDTO(String name, String phoneNo, LocalDateTime createdAt,
                          BigDecimal cash, BigDecimal online, String paymentMode,
                          Long orderId, Long cartId, String status) {
        this.name = name;
        this.phoneNo = phoneNo;
        this.createdAt = createdAt;
        this.cash = cash;
        this.online = online;
        this.paymentMode = paymentMode;
        this.orderId = orderId;
        this.cartId = cartId;
        this.status = status;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhoneNo() { return phoneNo; }
    public void setPhoneNo(String phoneNo) { this.phoneNo = phoneNo; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public BigDecimal getCash() { return cash; }
    public void setCash(BigDecimal cash) { this.cash = cash; }

    public BigDecimal getOnline() { return online; }
    public void setOnline(BigDecimal online) { this.online = online; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public Long getCartId() { return cartId; }
    public void setCartId(Long cartId) { this.cartId = cartId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCustomerAddress() { return customerAddress; }
    public void setCustomerAddress(String customerAddress) { this.customerAddress = customerAddress; }

    public String getBilledBy() { return billedBy; }
    public void setBilledBy(String billedBy) { this.billedBy = billedBy; }
}
