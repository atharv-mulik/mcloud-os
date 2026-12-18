package com.mcloud.cad;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "cad_files")
public class CadFile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "cad_code", nullable = false, length = 24)
    private String cadCode;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "s3_key", nullable = false, length = 512)
    private String s3Key;

    @Column(name = "thumbnail_s3_key", length = 512)
    private String thumbnailS3Key;

    @Column(name = "part_name", length = 200)
    private String partName;

    @Column(name = "part_number", length = 100)
    private String partNumber;

    @Column(nullable = false, length = 16)
    private String revision = "Rev A";

    @Column(name = "dims_mm", length = 100)
    private String dimsMm;

    @Column(name = "dims_in", length = 100)
    private String dimsIn;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "geometry_metadata", columnDefinition = "jsonb")
    private Map<String, Object> geometryMetadata = Map.of();

    @Column(name = "processing_status", nullable = false, length = 32)
    private String processingStatus = "PENDING";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public String getCadCode() { return cadCode; }
    public void setCadCode(String cadCode) { this.cadCode = cadCode; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getS3Key() { return s3Key; }
    public void setS3Key(String s3Key) { this.s3Key = s3Key; }
    public String getThumbnailS3Key() { return thumbnailS3Key; }
    public void setThumbnailS3Key(String thumbnailS3Key) { this.thumbnailS3Key = thumbnailS3Key; }
    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }
    public String getPartNumber() { return partNumber; }
    public void setPartNumber(String partNumber) { this.partNumber = partNumber; }
    public String getRevision() { return revision; }
    public void setRevision(String revision) { this.revision = revision; }
    public String getDimsMm() { return dimsMm; }
    public void setDimsMm(String dimsMm) { this.dimsMm = dimsMm; }
    public String getDimsIn() { return dimsIn; }
    public void setDimsIn(String dimsIn) { this.dimsIn = dimsIn; }
    public Map<String, Object> getGeometryMetadata() { return geometryMetadata; }
    public void setGeometryMetadata(Map<String, Object> geometryMetadata) { this.geometryMetadata = geometryMetadata; }
    public String getProcessingStatus() { return processingStatus; }
    public void setProcessingStatus(String processingStatus) { this.processingStatus = processingStatus; }
    public Instant getCreatedAt() { return createdAt; }
}
