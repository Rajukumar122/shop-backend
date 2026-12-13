package com.raju.product.dto;


public class CreateAttributeReq {

	private String name; // e.g. Color, Size, Fabric

	private String type; // string, number, enum, boolean

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}
	
	
	
}
