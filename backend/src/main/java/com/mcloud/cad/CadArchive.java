package com.mcloud.cad;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cad_archives")
public class CadArchive {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "cad_file_id", nullable = false)
    private UUID cadFileId;

    @Column(name = "prior_file_name", nullable = false, length = 255)
    private String priorFileName;

    @Column(name = "prior_s3_key", nullable = false, length = 512)
    private String priorS3Key;

    @Column(name = "prior_part_name", length = 200)
    private String priorPartName;

    @Column(name = "prior_part_number", length = 100)
    private String priorPartNumber;

    @Column(name = "prior_revision", nullable = false, length = 16)
    private String priorRevision;

    @Column(name = "archive_reason", columnDefinition = "text")
    private String archiveReason;

    @Column(name = "replaced_by_user_id")
    private UUID replacedByUserId;

    @Column(name = "superseded_by_file", length = 255)
    private String supersededByFile;

    @Column(name = "superseded_by_revision", length = 16)
    private String supersededByRevision;

    @Column(nullable = false, length = 32)
    private String status = "Superseded";

    @Column(name = "archived_at", nullable = false)
    private Instant archivedAt = Instant.now();

    public UUID getId() { return id; }
    public UUID getCadFileId() { return cadFileId; }
    public void setCadFileId(UUID cadFileId) { this.cadFileId = cadFileId; }
    public String getPriorFileName() { return priorFileName; }
    public void setPriorFileName(String priorFileName) { this.priorFileName = priorFileName; }
    public String getPriorS3Key() { return priorS3Key; }
    public void setPriorS3Key(String priorS3Key) { this.priorS3Key = priorS3Key; }
    public String getPriorPartName() { return priorPartName; }
    public void setPriorPartName(String priorPartName) { this.priorPartName = priorPartName; }
    public String getPriorPartNumber() { return priorPartNumber; }
    public void setPriorPartNumber(String priorPartNumber) { this.priorPartNumber = priorPartNumber; }
    public String getPriorRevision() { return priorRevision; }
    public void setPriorRevision(String priorRevision) { this.priorRevision = priorRevision; }
    public String getArchiveReason() { return archiveReason; }
    public void setArchiveReason(String archiveReason) { this.archiveReason = archiveReason; }
    public UUID getReplacedByUserId() { return replacedByUserId; }
    public void setReplacedByUserId(UUID replacedByUserId) { this.replacedByUserId = replacedByUserId; }
    public String getSupersededByFile() { return supersededByFile; }
    public void setSupersededByFile(String supersededByFile) { this.supersededByFile = supersededByFile; }
    public String getSupersededByRevision() { return supersededByRevision; }
    public void setSupersededByRevision(String supersededByRevision) { this.supersededByRevision = supersededByRevision; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getArchivedAt() { return archivedAt; }
}
