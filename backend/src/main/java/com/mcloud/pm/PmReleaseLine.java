package com.mcloud.pm;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "pm_release_lines")
public class PmReleaseLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "pm_project_id", nullable = false)
    private UUID pmProjectId;

    @Column(name = "quote_line_id", nullable = false)
    private UUID quoteLineId;

    @Column(name = "tooling_cogs", nullable = false, precision = 14, scale = 2)
    private BigDecimal toolingCogs = BigDecimal.ZERO;

    @Column(name = "ordered_qty", nullable = false)
    private int orderedQty = 1;

    public UUID getId() { return id; }
    public UUID getPmProjectId() { return pmProjectId; }
    public void setPmProjectId(UUID pmProjectId) { this.pmProjectId = pmProjectId; }
    public UUID getQuoteLineId() { return quoteLineId; }
    public void setQuoteLineId(UUID quoteLineId) { this.quoteLineId = quoteLineId; }
    public BigDecimal getToolingCogs() { return toolingCogs; }
    public void setToolingCogs(BigDecimal toolingCogs) { this.toolingCogs = toolingCogs; }
    public int getOrderedQty() { return orderedQty; }
    public void setOrderedQty(int orderedQty) { this.orderedQty = orderedQty; }
}
