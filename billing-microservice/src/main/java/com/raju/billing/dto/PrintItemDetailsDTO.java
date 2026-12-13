package com.raju.billing.dto;

import java.math.BigDecimal;

public class PrintItemDetailsDTO {
    private String sku;
    private String itemName;
    private String color;
    private String size;
    private BigDecimal actualPrice;   // BigDecimal
    private BigDecimal sellingPrice;  // BigDecimal
    private Integer quantity;

    // Getters & Setters
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public BigDecimal getActualPrice() { return actualPrice; }
    public void setActualPrice(BigDecimal actualPrice) { this.actualPrice = actualPrice; }

    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    @Override
    public String toString() {
        return "PrintItemDetailsDTO [sku=" + sku + ", itemName=" + itemName +
               ", color=" + color + ", size=" + size +
               ", actualPrice=" + actualPrice + ", sellingPrice=" + sellingPrice +
               ", quantity=" + quantity + "]";
    }
}
