package com.raju.product.dto;

public class AttributeAndValue {
	
	
	private Long id;
	private String name;
	private String value;
	private String created_by;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}

	public String getCreated_by() {
		return created_by;
	}

	public void setCreated_by(String created_by) {
		this.created_by = created_by;
	}

	@Override
	public String toString() {
		return "AttributeAndValue [id=" + id + ", name=" + name + ", value=" + value + ", created_by=" + created_by
				+ "]";
	}
	

}
