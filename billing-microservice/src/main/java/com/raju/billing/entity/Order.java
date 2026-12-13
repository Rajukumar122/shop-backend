package com.raju.billing.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "t_order", schema = "bms",
indexes = {
        @Index(name = "idx_order_user", columnList = "user_id"),
        @Index(name = "idx_order_cart", columnList = "cart_id")
    })
public class Order extends CreateUpdate {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long orderId;
	private Long cartId;
	private Long userId;
	private String paymantMode;
	private BigDecimal cash;
	private BigDecimal online;
	private String idempotencyKey;

	@Column(nullable = false, length = 30)
	private String status = OrderStatus.CONFIRMED.name();

	private LocalDateTime cancelledAt;

	@Column(length = 100)
	private String cancelledBy;

	@Column(length = 255)
	private String cancelReason;

	@Column(nullable = false)
	private Boolean stockDeducted = false;

	public Long getOrderId() {
		return orderId;
	}
	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}
	public Long getCartId() {
		return cartId;
	}
	public void setCartId(Long cartId) {
		this.cartId = cartId;
	}
	public Long getUserId() {
		return userId;
	}
	public void setUserId(Long userId) {
		this.userId = userId;
	}
	public String getPaymantMode() {
		return paymantMode;
	}
	public void setPaymantMode(String paymantMode) {
		this.paymantMode = paymantMode;
	}
	public BigDecimal getCash() {
		return cash;
	}
	public void setCash(BigDecimal cash) {
		this.cash = cash;
	}
	public BigDecimal getOnline() {
		return online;
	}
	public void setOnline(BigDecimal online) {
		this.online = online;
	}
	public String getIdempotencyKey() {
		return idempotencyKey;
	}
	public void setIdempotencyKey(String idempotencyKey) {
		this.idempotencyKey = idempotencyKey;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public LocalDateTime getCancelledAt() {
		return cancelledAt;
	}
	public void setCancelledAt(LocalDateTime cancelledAt) {
		this.cancelledAt = cancelledAt;
	}
	public String getCancelledBy() {
		return cancelledBy;
	}
	public void setCancelledBy(String cancelledBy) {
		this.cancelledBy = cancelledBy;
	}
	public String getCancelReason() {
		return cancelReason;
	}
	public void setCancelReason(String cancelReason) {
		this.cancelReason = cancelReason;
	}
	public Boolean getStockDeducted() {
		return stockDeducted;
	}
	public void setStockDeducted(Boolean stockDeducted) {
		this.stockDeducted = stockDeducted;
	}

	@Override
	public String toString() {
		return "Order [orderId=" + orderId + ", cartId=" + cartId + ", userId=" + userId + ", paymantMode="
				+ paymantMode + ", cash=" + cash + ", online=" + online + ", status=" + status + "]";
	}
}
