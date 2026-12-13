package com.raju.product.dto;

public class CartItemRequest {
	@Override
	public String toString() {
		return "ItemRequest [sku=" + sku + ", quantity=" + quantity + "]";
	}
	private String sku;
	private Long quantity;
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
	
	
}
