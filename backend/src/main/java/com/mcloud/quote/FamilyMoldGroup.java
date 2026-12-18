package com.mcloud.quote;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "family_mold_groups")
public class FamilyMoldGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "quote_id", nullable = false)
    private UUID quoteId;

    @Column(name = "group_code", nullable = false, length = 24)
    private String groupCode;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "allocation_mode", nullable = false, length = 32)
    private String allocationMode = "EQUAL";

    @Column(name = "shared_tool_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal sharedToolCost = BigDecimal.ZERO;

    @Column(name = "include_on_printed_quote", nullable = false)
    private boolean includeOnPrintedQuote = true;

    public UUID getId() { return id; }
    public UUID getQuoteId() { return quoteId; }
    public void setQuoteId(UUID quoteId) { this.quoteId = quoteId; }
    public String getGroupCode() { return groupCode; }
    public void setGroupCode(String groupCode) { this.groupCode = groupCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAllocationMode() { return allocationMode; }
    public void setAllocationMode(String allocationMode) { this.allocationMode = allocationMode; }
    public BigDecimal getSharedToolCost() { return sharedToolCost; }
    public void setSharedToolCost(BigDecimal sharedToolCost) { this.sharedToolCost = sharedToolCost; }
    public boolean isIncludeOnPrintedQuote() { return includeOnPrintedQuote; }
    public void setIncludeOnPrintedQuote(boolean includeOnPrintedQuote) { this.includeOnPrintedQuote = includeOnPrintedQuote; }
}
