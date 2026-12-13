package com.raju.product.dto;

import java.util.List;

public class ProductRequest {

	private String name;
	private String description;
	private Long categoryId;
	private List<VariantRequest> variants;
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public Long getCategoryId() {
		return categoryId;
	}
	public void setCategoryId(Long categoryId) {
		this.categoryId = categoryId;
	}
	public List<VariantRequest> getVariants() {
		return variants;
	}
	public void setVariants(List<VariantRequest> variants) {
		this.variants = variants;
	}

}
