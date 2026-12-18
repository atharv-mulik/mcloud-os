package com.mcloud.quote;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "quote_lines")
public class QuoteLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "quote_id", nullable = false)
    private UUID quoteId;

    @Column(name = "design_requirement_id")
    private UUID designRequirementId;

    @Column(name = "family_group_id")
    private UUID familyGroupId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "include_on_printed_quote", nullable = false)
    private boolean includeOnPrintedQuote = true;

    @Column(name = "design_name", length = 200)
    private String designName;

    @Column(name = "part_number", length = 100)
    private String partNumber;

    @Column(length = 16)
    private String revision;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(length = 80)
    private String process;

    @Column(length = 100)
    private String material;

    @Column(length = 80)
    private String colour;

    @Column(length = 80)
    private String finish;

    @Column(length = 80)
    private String texture;

    @Column(length = 80)
    private String tolerance;

    @Column(name = "hs_code", length = 32)
    private String hsCode = "3926.90";

    @Column(name = "tooling_strategy", length = 64)
    private String toolingStrategy = "Standalone tool";

    private Integer cavitation = 1;

    @Column(name = "tool_number", length = 64)
    private String toolNumber;

    @Column(name = "tool_steel", length = 64)
    private String toolSteel = "P20";

    @Column(name = "lead_time", length = 64)
    private String leadTime;

    @Column(name = "tooling_supplier_cogs", nullable = false, precision = 14, scale = 2)
    private BigDecimal toolingSupplierCogs = BigDecimal.ZERO;

    @Column(name = "tooling_margin_pct", nullable = false, precision = 5, scale = 1)
    private BigDecimal toolingMarginPct = BigDecimal.valueOf(30.0);

    @Column(name = "customer_tool_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal customerToolPrice = BigDecimal.ZERO;

    @Column(name = "nre_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal nreCost = BigDecimal.ZERO;

    @Column(name = "annual_volume")
    private Integer annualVolume = 10000;

    private Integer moq = 1000;

    @Column(name = "batch_size")
    private Integer batchSize = 1000;

    @Column(name = "zonos_ddp_enabled", nullable = false)
    private boolean zonosDdpEnabled = true;

    @Column(name = "line_notes", columnDefinition = "text")
    private String lineNotes;

    public UUID getId() { return id; }
    public UUID getQuoteId() { return quoteId; }
    public void setQuoteId(UUID quoteId) { this.quoteId = quoteId; }
    public UUID getDesignRequirementId() { return designRequirementId; }
    public void setDesignRequirementId(UUID designRequirementId) { this.designRequirementId = designRequirementId; }
    public UUID getFamilyGroupId() { return familyGroupId; }
    public void setFamilyGroupId(UUID familyGroupId) { this.familyGroupId = familyGroupId; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isIncludeOnPrintedQuote() { return includeOnPrintedQuote; }
    public void setIncludeOnPrintedQuote(boolean includeOnPrintedQuote) { this.includeOnPrintedQuote = includeOnPrintedQuote; }
    public String getDesignName() { return designName; }
    public void setDesignName(String designName) { this.designName = designName; }
    public String getPartNumber() { return partNumber; }
    public void setPartNumber(String partNumber) { this.partNumber = partNumber; }
    public String getRevision() { return revision; }
    public void setRevision(String revision) { this.revision = revision; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getProcess() { return process; }
    public void setProcess(String process) { this.process = process; }
    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }
    public String getColour() { return colour; }
    public void setColour(String colour) { this.colour = colour; }
    public String getFinish() { return finish; }
    public void setFinish(String finish) { this.finish = finish; }
    public String getTexture() { return texture; }
    public void setTexture(String texture) { this.texture = texture; }
    public String getTolerance() { return tolerance; }
    public void setTolerance(String tolerance) { this.tolerance = tolerance; }
    public String getHsCode() { return hsCode; }
    public void setHsCode(String hsCode) { this.hsCode = hsCode; }
    public String getToolingStrategy() { return toolingStrategy; }
    public void setToolingStrategy(String toolingStrategy) { this.toolingStrategy = toolingStrategy; }
    public Integer getCavitation() { return cavitation; }
    public void setCavitation(Integer cavitation) { this.cavitation = cavitation; }
    public String getToolNumber() { return toolNumber; }
    public void setToolNumber(String toolNumber) { this.toolNumber = toolNumber; }
    public String getToolSteel() { return toolSteel; }
    public void setToolSteel(String toolSteel) { this.toolSteel = toolSteel; }
    public String getLeadTime() { return leadTime; }
    public void setLeadTime(String leadTime) { this.leadTime = leadTime; }
    public BigDecimal getToolingSupplierCogs() { return toolingSupplierCogs; }
    public void setToolingSupplierCogs(BigDecimal toolingSupplierCogs) { this.toolingSupplierCogs = toolingSupplierCogs; }
    public BigDecimal getToolingMarginPct() { return toolingMarginPct; }
    public void setToolingMarginPct(BigDecimal toolingMarginPct) { this.toolingMarginPct = toolingMarginPct; }
    public BigDecimal getCustomerToolPrice() { return customerToolPrice; }
    public void setCustomerToolPrice(BigDecimal customerToolPrice) { this.customerToolPrice = customerToolPrice; }
    public BigDecimal getNreCost() { return nreCost; }
    public void setNreCost(BigDecimal nreCost) { this.nreCost = nreCost; }
    public Integer getAnnualVolume() { return annualVolume; }
    public void setAnnualVolume(Integer annualVolume) { this.annualVolume = annualVolume; }
    public Integer getMoq() { return moq; }
    public void setMoq(Integer moq) { this.moq = moq; }
    public Integer getBatchSize() { return batchSize; }
    public void setBatchSize(Integer batchSize) { this.batchSize = batchSize; }
    public boolean isZonosDdpEnabled() { return zonosDdpEnabled; }
    public void setZonosDdpEnabled(boolean zonosDdpEnabled) { this.zonosDdpEnabled = zonosDdpEnabled; }
    public String getLineNotes() { return lineNotes; }
    public void setLineNotes(String lineNotes) { this.lineNotes = lineNotes; }
}
