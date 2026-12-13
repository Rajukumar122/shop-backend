package com.raju.product.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "t_attribute", schema = "pms")
public class Attribute extends CreateUpdate {
	
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long attributeId;

	@Column(nullable = false, length = 100)
	private String name; // e.g. Color, Size, Fabric

	@Column(nullable = false, length = 50)
	private String type; // string, number, enum, boolean

	// Getters & Setters
	public Long getAttributeId() {
		return attributeId;
	}

	public void setAttributeId(Long attributeId) {
		this.attributeId = attributeId;
	}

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
