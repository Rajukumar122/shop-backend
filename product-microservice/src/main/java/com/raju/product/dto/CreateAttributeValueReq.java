package com.raju.product.dto;

import java.util.List;
import java.util.UUID;


public class CreateAttributeValueReq {

	private String itemId;

	private List<AttributeValueRequest> values;
	
	public List<AttributeValueRequest> getValues() {
		return values;
	}

	public void setValues(List<AttributeValueRequest> values) {
		this.values = values;
	}

	public String getItemId() {
		return itemId;
	}

	public void setItemId(String itemId) {
		this.itemId = itemId;
	}
	
	
}
