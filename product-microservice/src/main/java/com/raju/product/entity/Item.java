package com.raju.product.entity;


import java.util.UUID;

import com.raju.product.utility.ProductUtil;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "t_item", schema = "pms",
indexes = {
        @Index(name = "idx_item_sku", columnList = "sku"),
        @Index(name = "idx_item_id", columnList = "item_id")
    })
public class Item extends CreateUpdate{
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long itemId;
	private String sku; // e.g., MAN-SHIRT-FORMAL-RED-5-1023
	private Long variantId;
	private String itemName;
	
	

	public String getItemName() {
		return itemName;
	}

	public void setItemName(String itemName) {
		this.itemName = itemName;
	}

	public String getSku() {
		return sku;
	}

	public void setSku(String sku) {
		this.sku = sku;
	}

	public Long getVariantId() {
		return variantId;
	}

	public void setVariantId(Long variantId) {
		this.variantId = variantId;
	}

	public Long getItemId() {
		return itemId;
	}

	public void setItemId(Long itemId) {
		this.itemId = itemId;
	}

	public void generateSku() {
		String uniqueKey = UUID.randomUUID().toString().substring(0, 7).toUpperCase(); // short UUID

		long timePart = System.currentTimeMillis();

		this.sku = timePart + uniqueKey;

	}
}
