package com.raju.billing.dto;

public interface BillingItemDetailsDTO {
    Long getCartId();      // add cartId in query
    Long getItemId();      // add itemId in query
    String getSku();
    String getItemName();
    String getColor();
    String getSize();
    Double getActualPrice();   // numeric
    Double getSellingPrice();  // numeric
    Integer getQuantity();
}
