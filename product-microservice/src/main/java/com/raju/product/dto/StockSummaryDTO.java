package com.raju.product.dto;

import java.math.BigDecimal;

public class StockSummaryDTO {
    private long totalSkus;
    private long totalUnits;
    private long inStockCount;
    private long lowStockCount;
    private long outOfStockCount;
    private BigDecimal totalSellingValue;

    public long getTotalSkus() { return totalSkus; }
    public void setTotalSkus(long totalSkus) { this.totalSkus = totalSkus; }

    public long getTotalUnits() { return totalUnits; }
    public void setTotalUnits(long totalUnits) { this.totalUnits = totalUnits; }

    public long getInStockCount() { return inStockCount; }
    public void setInStockCount(long inStockCount) { this.inStockCount = inStockCount; }

    public long getLowStockCount() { return lowStockCount; }
    public void setLowStockCount(long lowStockCount) { this.lowStockCount = lowStockCount; }

    public long getOutOfStockCount() { return outOfStockCount; }
    public void setOutOfStockCount(long outOfStockCount) { this.outOfStockCount = outOfStockCount; }

    public BigDecimal getTotalSellingValue() { return totalSellingValue; }
    public void setTotalSellingValue(BigDecimal totalSellingValue) { this.totalSellingValue = totalSellingValue; }
}
