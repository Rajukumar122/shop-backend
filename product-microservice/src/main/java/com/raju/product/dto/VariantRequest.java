package com.raju.product.dto;

import java.util.List;

public class VariantRequest {

	private String name;
	private String status;
	private List<ItemRequest> items;
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public List<ItemRequest> getItems() {
		return items;
	}
	public void setItems(List<ItemRequest> items) {
		this.items = items;
	}

	// Getters & Setters

}
