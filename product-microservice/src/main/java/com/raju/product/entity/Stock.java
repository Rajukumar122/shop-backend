package com.raju.product.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "t_stock", schema = "pms", indexes = {
    @Index(name = "idx_stock_sku", columnList = "sku"),
    @Index(name = "idx_stock_qty_threshold", columnList = "quantity,reorder_threshold"),
    @Index(name = "idx_stock_variant_id", columnList = "variant_id")
})
public class Stock extends CreateUpdate {

    public static final int DEFAULT_REORDER_THRESHOLD = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long stockId;

    @Column(name = "variant_id")
    private Long variantId;

    @Column(name = "item_id", unique = true)
    private Long itemId;

    @Column(name = "sku", length = 120)
    private String sku;

    @Column(nullable = false)
    private Integer quantity = 0;

    @Column(name = "reorder_threshold", nullable = false)
    private Integer reorderThreshold = DEFAULT_REORDER_THRESHOLD;

    private Long warehouseId;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    public Long getStockId() {
        return stockId;
    }

    public void setStockId(Long stockId) {
        this.stockId = stockId;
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

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Integer getReorderThreshold() {
        return reorderThreshold;
    }

    public void setReorderThreshold(Integer reorderThreshold) {
        this.reorderThreshold = reorderThreshold;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public StockStatus resolveStatus() {
        int qty = quantity != null ? quantity : 0;
        int threshold = reorderThreshold != null ? reorderThreshold : DEFAULT_REORDER_THRESHOLD;
        return StockStatus.from(qty, threshold);
    }
}
