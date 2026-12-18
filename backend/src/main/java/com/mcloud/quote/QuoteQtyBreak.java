package com.mcloud.quote;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "quote_qty_breaks")
public class QuoteQtyBreak {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "quote_line_id", nullable = false)
    private UUID quoteLineId;

    @Column(name = "break_order", nullable = false)
    private int breakOrder;

    @Column(nullable = false)
    private int qty;

    @Column(name = "supplier_cogs", nullable = false, precision = 14, scale = 4)
    private BigDecimal supplierCogs = BigDecimal.ZERO;

    @Column(name = "margin_pct", nullable = false, precision = 5, scale = 1)
    private BigDecimal marginPct = BigDecimal.valueOf(34.0);

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    public UUID getId() { return id; }
    public UUID getQuoteLineId() { return quoteLineId; }
    public void setQuoteLineId(UUID quoteLineId) { this.quoteLineId = quoteLineId; }
    public int getBreakOrder() { return breakOrder; }
    public void setBreakOrder(int breakOrder) { this.breakOrder = breakOrder; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }
    public BigDecimal getSupplierCogs() { return supplierCogs; }
    public void setSupplierCogs(BigDecimal supplierCogs) { this.supplierCogs = supplierCogs; }
    public BigDecimal getMarginPct() { return marginPct; }
    public void setMarginPct(BigDecimal marginPct) { this.marginPct = marginPct; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
}
