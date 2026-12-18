package com.mcloud.cad;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "drawings")
public class Drawing {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "drawing_code", nullable = false, length = 24)
    private String drawingCode;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "matched_cad_file_id")
    private UUID matchedCadFileId;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "s3_key", nullable = false, length = 512)
    private String s3Key;

    @Column(name = "extracted_material", length = 120)
    private String extractedMaterial;

    @Column(name = "extracted_finish", length = 120)
    private String extractedFinish;

    @Column(name = "extracted_tolerance", length = 120)
    private String extractedTolerance;

    @Column(name = "extracted_inspection", length = 120)
    private String extractedInspection;

    @Column(name = "extraction_confidence", precision = 4, scale = 3)
    private BigDecimal extractionConfidence;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extraction_evidence", columnDefinition = "jsonb")
    private Map<String, Object> extractionEvidence = Map.of();

    @Column(name = "processing_status", nullable = false, length = 32)
    private String processingStatus = "PENDING";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public String getDrawingCode() { return drawingCode; }
    public void setDrawingCode(String drawingCode) { this.drawingCode = drawingCode; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public UUID getMatchedCadFileId() { return matchedCadFileId; }
    public void setMatchedCadFileId(UUID matchedCadFileId) { this.matchedCadFileId = matchedCadFileId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getS3Key() { return s3Key; }
    public void setS3Key(String s3Key) { this.s3Key = s3Key; }
    public String getExtractedMaterial() { return extractedMaterial; }
    public void setExtractedMaterial(String extractedMaterial) { this.extractedMaterial = extractedMaterial; }
    public String getExtractedFinish() { return extractedFinish; }
    public void setExtractedFinish(String extractedFinish) { this.extractedFinish = extractedFinish; }
    public String getExtractedTolerance() { return extractedTolerance; }
    public void setExtractedTolerance(String extractedTolerance) { this.extractedTolerance = extractedTolerance; }
    public String getExtractedInspection() { return extractedInspection; }
    public void setExtractedInspection(String extractedInspection) { this.extractedInspection = extractedInspection; }
    public BigDecimal getExtractionConfidence() { return extractionConfidence; }
    public void setExtractionConfidence(BigDecimal extractionConfidence) { this.extractionConfidence = extractionConfidence; }
    public Map<String, Object> getExtractionEvidence() { return extractionEvidence; }
    public void setExtractionEvidence(Map<String, Object> extractionEvidence) { this.extractionEvidence = extractionEvidence; }
    public String getProcessingStatus() { return processingStatus; }
    public void setProcessingStatus(String processingStatus) { this.processingStatus = processingStatus; }
    public Instant getCreatedAt() { return createdAt; }
}
