package com.raju.billing.dto;

import java.math.BigDecimal;

public class CartItemRequest {
	@Override
	public String toString() {
		return "ItemRequest [sku=" + sku + ", quantity=" + quantity + "]";
	}
	private String sku;
	private Long quantity;
	private BigDecimal price;
	public String getSku() {
		return sku;
	}
	public void setSku(String sku) {
		this.sku = sku;
	}
	public Long getQuantity() {
		return quantity;
	}
	public void setQuantity(Long quantity) {
		this.quantity = quantity;
	}
	public BigDecimal getPrice() {
		return price;
	}
	public void setPrice(BigDecimal price) {
		this.price = price;
	}
	
	
}
