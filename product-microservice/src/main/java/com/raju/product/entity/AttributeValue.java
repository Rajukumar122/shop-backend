package com.raju.product.entity;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "t_attribute_value", schema = "pms",
indexes = {
        @Index(name = "idx_attr_value_item_attr", columnList = "item_id,attribute_id")
    })
public class AttributeValue extends CreateUpdate {
	
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

	@Column(name = "item_id",  nullable = false)
	private Long itemId;

	@Column(name = "attribute_id",  nullable = false)
	private Long attributeId;

	@Column(nullable = false, length = 255)
	private String value; // e.g. "Red", "42", "Cotton"

	// Getters & Setters
	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	

	public Long getItemId() {
		return itemId;
	}

	public void setItemId(Long itemId) {
		this.itemId = itemId;
	}

	public Long getAttributeId() {
		return attributeId;
	}

	public void setAttributeId(Long attributeId) {
		this.attributeId = attributeId;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}
}
