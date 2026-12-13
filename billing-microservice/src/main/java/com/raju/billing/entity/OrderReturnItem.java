package com.raju.billing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "t_order_return_item", schema = "bms")
public class OrderReturnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long returnItemId;

    @Column(nullable = false)
    private Long returnId;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false, length = 120)
    private String sku;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private Boolean restockable = true;

    public Long getReturnItemId() { return returnItemId; }
    public void setReturnItemId(Long returnItemId) { this.returnItemId = returnItemId; }

    public Long getReturnId() { return returnId; }
    public void setReturnId(Long returnId) { this.returnId = returnId; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Boolean getRestockable() { return restockable; }
    public void setRestockable(Boolean restockable) { this.restockable = restockable; }
}
