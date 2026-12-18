package com.mcloud.order;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_lines")
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "quote_line_id", nullable = false)
    private UUID quoteLineId;

    @Column(name = "part_number", length = 100)
    private String partNumber;

    @Column(name = "tooling_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal toolingPrice = BigDecimal.ZERO;

    @Column(name = "production_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal productionPrice = BigDecimal.ZERO;

    @Column(name = "ordered_qty", nullable = false)
    private int orderedQty = 1;

    public UUID getId() { return id; }
    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public UUID getQuoteLineId() { return quoteLineId; }
    public void setQuoteLineId(UUID quoteLineId) { this.quoteLineId = quoteLineId; }
    public String getPartNumber() { return partNumber; }
    public void setPartNumber(String partNumber) { this.partNumber = partNumber; }
    public BigDecimal getToolingPrice() { return toolingPrice; }
    public void setToolingPrice(BigDecimal toolingPrice) { this.toolingPrice = toolingPrice; }
    public BigDecimal getProductionPrice() { return productionPrice; }
    public void setProductionPrice(BigDecimal productionPrice) { this.productionPrice = productionPrice; }
    public int getOrderedQty() { return orderedQty; }
    public void setOrderedQty(int orderedQty) { this.orderedQty = orderedQty; }
}
