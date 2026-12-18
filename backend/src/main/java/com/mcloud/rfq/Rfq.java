package com.mcloud.rfq;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rfqs")
public class Rfq {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "rfq_code", nullable = false, unique = true, length = 32)
    private String rfqCode;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(nullable = false, length = 32)
    private String status = "Submitted";

    @Column(name = "queue_status", nullable = false, length = 32)
    private String queueStatus = "New RFQ";

    @Column(nullable = false, length = 64)
    private String stage = "Sales Review";

    @Column(name = "sales_review_status", nullable = false, length = 32)
    private String salesReviewStatus = "Pending";

    @Column(name = "engineering_notes", columnDefinition = "text")
    private String engineeringNotes;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    public UUID getId() { return id; }
    public String getRfqCode() { return rfqCode; }
    public void setRfqCode(String rfqCode) { this.rfqCode = rfqCode; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getQueueStatus() { return queueStatus; }
    public void setQueueStatus(String queueStatus) { this.queueStatus = queueStatus; }
    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }
    public String getSalesReviewStatus() { return salesReviewStatus; }
    public void setSalesReviewStatus(String salesReviewStatus) { this.salesReviewStatus = salesReviewStatus; }
    public String getEngineeringNotes() { return engineeringNotes; }
    public void setEngineeringNotes(String engineeringNotes) { this.engineeringNotes = engineeringNotes; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
}
