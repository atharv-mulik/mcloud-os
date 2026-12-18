package com.mcloud.quote;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "quotes")
public class Quote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "quote_number", nullable = false, unique = true, length = 32)
    private String quoteNumber;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(nullable = false)
    private int revision = 1;

    @Column(name = "is_locked", nullable = false)
    private boolean locked;

    @Column(name = "is_finalized", nullable = false)
    private boolean finalized;

    @Column(name = "quote_date", nullable = false)
    private LocalDate quoteDate = LocalDate.now();

    @Column(name = "valid_till")
    private LocalDate validTill = LocalDate.now().plusDays(30);

    @Column(length = 40)
    private String incoterms = "DDP";

    @Column(name = "payment_terms", length = 100)
    private String paymentTerms = "50/50 Tooling, Net 30 Parts";

    @Column(name = "pricing_display_mode", length = 64)
    private String pricingDisplayMode = "Unit pricing + line totals";

    @Column(name = "duties_taxes_shipping", nullable = false, precision = 14, scale = 2)
    private BigDecimal dutiesTaxesShipping = BigDecimal.ZERO;

    @Column(name = "customer_notes", columnDefinition = "text")
    private String customerNotes;

    @Column(name = "internal_notes", columnDefinition = "text")
    private String internalNotes;

    @Column(columnDefinition = "text")
    private String disclaimer = "Pricing subject to Final DFM sign-off and material index verification.";

    @Column(name = "terms_conditions", columnDefinition = "text")
    private String termsConditions = "Standard PrintForm / MCLOUD Tooling & Production Terms apply. 50% tooling deposit on PO, 50% on T1 sample approval. Production Net 30.";

    @Column(name = "preview_status", length = 32)
    private String previewStatus = "Not Previewed";

    @Column(name = "print_status", length = 32)
    private String printStatus = "Not Issued";

    @Column(name = "issued_pdf_s3_key", length = 512)
    private String issuedPdfS3Key;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public UUID getId() { return id; }
    public String getQuoteNumber() { return quoteNumber; }
    public void setQuoteNumber(String quoteNumber) { this.quoteNumber = quoteNumber; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public int getRevision() { return revision; }
    public void setRevision(int revision) { this.revision = revision; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    public boolean isFinalized() { return finalized; }
    public void setFinalized(boolean finalized) { this.finalized = finalized; }
    public LocalDate getQuoteDate() { return quoteDate; }
    public void setQuoteDate(LocalDate quoteDate) { this.quoteDate = quoteDate; }
    public LocalDate getValidTill() { return validTill; }
    public void setValidTill(LocalDate validTill) { this.validTill = validTill; }
    public String getIncoterms() { return incoterms; }
    public void setIncoterms(String incoterms) { this.incoterms = incoterms; }
    public String getPaymentTerms() { return paymentTerms; }
    public void setPaymentTerms(String paymentTerms) { this.paymentTerms = paymentTerms; }
    public String getPricingDisplayMode() { return pricingDisplayMode; }
    public void setPricingDisplayMode(String pricingDisplayMode) { this.pricingDisplayMode = pricingDisplayMode; }
    public BigDecimal getDutiesTaxesShipping() { return dutiesTaxesShipping; }
    public void setDutiesTaxesShipping(BigDecimal dutiesTaxesShipping) { this.dutiesTaxesShipping = dutiesTaxesShipping; }
    public String getCustomerNotes() { return customerNotes; }
    public void setCustomerNotes(String customerNotes) { this.customerNotes = customerNotes; }
    public String getInternalNotes() { return internalNotes; }
    public void setInternalNotes(String internalNotes) { this.internalNotes = internalNotes; }
    public String getDisclaimer() { return disclaimer; }
    public void setDisclaimer(String disclaimer) { this.disclaimer = disclaimer; }
    public String getTermsConditions() { return termsConditions; }
    public void setTermsConditions(String termsConditions) { this.termsConditions = termsConditions; }
    public String getPreviewStatus() { return previewStatus; }
    public void setPreviewStatus(String previewStatus) { this.previewStatus = previewStatus; }
    public String getPrintStatus() { return printStatus; }
    public void setPrintStatus(String printStatus) { this.printStatus = printStatus; }
    public String getIssuedPdfS3Key() { return issuedPdfS3Key; }
    public void setIssuedPdfS3Key(String issuedPdfS3Key) { this.issuedPdfS3Key = issuedPdfS3Key; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
