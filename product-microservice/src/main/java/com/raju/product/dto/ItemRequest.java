package com.raju.product.dto;

import java.util.List;

public class ItemRequest {

	private String sku;
	private String itemName;
	private List<AttributeValueRequest> attributes;
	public String getSku() {
		return sku;
	}
	public void setSku(String sku) {
		this.sku = sku;
	}
	public String getItemName() {
		return itemName;
	}
	public void setItemName(String itemName) {
		this.itemName = itemName;
	}
	public List<AttributeValueRequest> getAttributes() {
		return attributes;
	}
	public void setAttributes(List<AttributeValueRequest> attributes) {
		this.attributes = attributes;
	}

	// Getters & Setters

}
