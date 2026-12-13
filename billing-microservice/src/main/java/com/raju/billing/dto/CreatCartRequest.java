package com.raju.billing.dto;

import java.util.List;

public class CreatCartRequest {	
	
	private List<CartItemRequest> itemList;
	
	private String idempotencyKey;

	public List<CartItemRequest> getItemList() {
		return itemList;
	}

	public void setItemList(List<CartItemRequest> itemList) {
		this.itemList = itemList;
	}

	@Override
	public String toString() {
		return "CreatCartRequest [itemList=" + itemList + "]";
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public void setIdempotencyKey(String idempotencyKey) {
		this.idempotencyKey = idempotencyKey;
	}
	
	

}
