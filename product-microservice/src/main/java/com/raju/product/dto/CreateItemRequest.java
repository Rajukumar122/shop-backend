package com.raju.product.dto;

import java.util.UUID;

public class CreateItemRequest {

	private String variantId;
	private String itemName;

	public String getVariantId() {
		return variantId;
	}

	public void setVariantId(String variantId) {
		this.variantId = variantId;
	}

	public String getItemName() {
		return itemName;
	}

	public void setItemName(String itemName) {
		this.itemName = itemName;
	}

	

}
