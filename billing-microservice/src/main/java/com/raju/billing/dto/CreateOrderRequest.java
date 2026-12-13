package com.raju.billing.dto;

import java.math.BigDecimal;

public class CreateOrderRequest {
	
	private AddUserRequest user;
	private Long cartId;
	private String paymentMode;
	private BigDecimal online;
	private BigDecimal cash;
	private String idempotencyKey;
	private String createdBy;
	
	
	public AddUserRequest getUser() {
		return user;
	}
	public void setUser(AddUserRequest user) {
		this.user = user;
	}
	public Long getCartId() {
		return cartId;
	}
	public void setCartId(Long cartId) {
		this.cartId = cartId;
	}
	public String getPaymentMode() {
		return paymentMode;
	}
	public void setPaymentMode(String paymentMode) {
		this.paymentMode = paymentMode;
	}
	public BigDecimal getOnline() {
		return online;
	}
	public void setOnline(BigDecimal online) {
		this.online = online;
	}
	public BigDecimal getCash() {
		return cash;
	}
	public void setCash(BigDecimal cash) {
		this.cash = cash;
	}
	@Override
	public String toString() {
		return "CreateOrderRequest [user=" + user + ", cartId=" + cartId + ", paymentMode=" + paymentMode + ", online="
				+ online + ", cash=" + cash + "]";
	}
	public String getIdempotencyKey() {
		return idempotencyKey;
	}
	public void setIdempotencyKey(String idempotencyKey) {
		this.idempotencyKey = idempotencyKey;
	}
	public String getCreatedBy() {
		return createdBy;
	}
	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}
	

}
