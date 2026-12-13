package com.raju.product.dto;

import java.util.List;

public class CreatCartRequest {	
	
	private List<CartItemRequest> itemList;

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
	
	

}
