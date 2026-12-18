package com.mcloud.crm;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "reorder_cart_lines")
public class ReorderCartLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reorder_cart_id", nullable = false)
    private UUID reorderCartId;

    @Column(name = "source_order_line_id")
    private UUID sourceOrderLineId;

    @Column(name = "part_number", length = 100)
    private String partNumber;

    @Column(name = "design_name", length = 200)
    private String designName;

    @Column(length = 16)
    private String revision;

    @Column(name = "tooling_id", length = 64)
    private String toolingId;

    @Column(name = "previous_po", length = 100)
    private String previousPo;

    @Column(name = "previous_quote_number", length = 32)
    private String previousQuoteNumber;

    @Column(name = "supplier_name", length = 120)
    private String supplierName;

    @Column(nullable = false)
    private boolean included = true;

    @Column(nullable = false)
    private int qty = 1000;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ONE;

    @Column(name = "requested_ship_date")
    private LocalDate requestedShipDate;

    @Column(columnDefinition = "text")
    private String notes;

    public UUID getId() { return id; }
    public UUID getReorderCartId() { return reorderCartId; }
    public void setReorderCartId(UUID reorderCartId) { this.reorderCartId = reorderCartId; }
    public UUID getSourceOrderLineId() { return sourceOrderLineId; }
    public void setSourceOrderLineId(UUID sourceOrderLineId) { this.sourceOrderLineId = sourceOrderLineId; }
    public String getPartNumber() { return partNumber; }
    public void setPartNumber(String partNumber) { this.partNumber = partNumber; }
    public String getDesignName() { return designName; }
    public void setDesignName(String designName) { this.designName = designName; }
    public String getRevision() { return revision; }
    public void setRevision(String revision) { this.revision = revision; }
    public String getToolingId() { return toolingId; }
    public void setToolingId(String toolingId) { this.toolingId = toolingId; }
    public String getPreviousPo() { return previousPo; }
    public void setPreviousPo(String previousPo) { this.previousPo = previousPo; }
    public String getPreviousQuoteNumber() { return previousQuoteNumber; }
    public void setPreviousQuoteNumber(String previousQuoteNumber) { this.previousQuoteNumber = previousQuoteNumber; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public boolean isIncluded() { return included; }
    public void setIncluded(boolean included) { this.included = included; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public LocalDate getRequestedShipDate() { return requestedShipDate; }
    public void setRequestedShipDate(LocalDate requestedShipDate) { this.requestedShipDate = requestedShipDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
