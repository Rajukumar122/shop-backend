package com.raju.product.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "t_variant", schema = "pms")
public class Variant extends CreateUpdate {
	
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long variantId;

	@Column(name = "product_id", nullable = false)
	private Long productId;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 50)
	private String status = "active";

	public Long getVariantId() {
		return variantId;
	}

	public void setVariantId(Long variantId) {
		this.variantId = variantId;
	}

	public Long getProductId() {
		return productId;
	}

	public void setProductId(Long productId) {
		this.productId = productId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	
	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	// getters and setters

}
