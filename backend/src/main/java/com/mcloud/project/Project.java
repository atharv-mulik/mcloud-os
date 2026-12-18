package com.mcloud.project;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "project_code", nullable = false, unique = true, length = 32)
    private String projectCode;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "primary_contact_id")
    private UUID primaryContactId;

    @Column(name = "assigned_pm_user_id")
    private UUID assignedPmUserId;

    @Column(name = "rfq_origin", nullable = false, length = 40)
    private String rfqOrigin;

    @Column(name = "rfq_origin_source", nullable = false, length = 120)
    private String rfqOriginSource;

    @Column(name = "target_process", length = 80)
    private String targetProcess;

    @Column(name = "inferred_tooling_asset", length = 64)
    private String inferredToolingAsset;

    @Column(name = "quote_path", nullable = false, length = 32)
    private String quotePath = "GUIDED";

    @Column(name = "engineering_help_requested", nullable = false)
    private boolean engineeringHelpRequested;

    @Column(nullable = false, length = 32)
    private String complexity = "MEDIUM";

    @Column(name = "end_use_description", columnDefinition = "text")
    private String endUseDescription;

    @Column(name = "upload_notes", columnDefinition = "text")
    private String uploadNotes;

    @Column(name = "flow_stage", nullable = false, length = 64)
    private String flowStage = "Portal Intake";

    @Column(name = "purchasable_status", nullable = false, length = 64)
    private String purchasableStatus = "Non-purchasable";

    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public UUID getId() { return id; }
    public String getProjectCode() { return projectCode; }
    public void setProjectCode(String projectCode) { this.projectCode = projectCode; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public UUID getPrimaryContactId() { return primaryContactId; }
    public void setPrimaryContactId(UUID primaryContactId) { this.primaryContactId = primaryContactId; }
    public UUID getAssignedPmUserId() { return assignedPmUserId; }
    public void setAssignedPmUserId(UUID assignedPmUserId) { this.assignedPmUserId = assignedPmUserId; }
    public String getRfqOrigin() { return rfqOrigin; }
    public void setRfqOrigin(String rfqOrigin) { this.rfqOrigin = rfqOrigin; }
    public String getRfqOriginSource() { return rfqOriginSource; }
    public void setRfqOriginSource(String rfqOriginSource) { this.rfqOriginSource = rfqOriginSource; }
    public String getTargetProcess() { return targetProcess; }
    public void setTargetProcess(String targetProcess) { this.targetProcess = targetProcess; }
    public String getInferredToolingAsset() { return inferredToolingAsset; }
    public void setInferredToolingAsset(String inferredToolingAsset) { this.inferredToolingAsset = inferredToolingAsset; }
    public String getQuotePath() { return quotePath; }
    public void setQuotePath(String quotePath) { this.quotePath = quotePath; }
    public boolean isEngineeringHelpRequested() { return engineeringHelpRequested; }
    public void setEngineeringHelpRequested(boolean engineeringHelpRequested) { this.engineeringHelpRequested = engineeringHelpRequested; }
    public String getComplexity() { return complexity; }
    public void setComplexity(String complexity) { this.complexity = complexity; }
    public String getEndUseDescription() { return endUseDescription; }
    public void setEndUseDescription(String endUseDescription) { this.endUseDescription = endUseDescription; }
    public String getUploadNotes() { return uploadNotes; }
    public void setUploadNotes(String uploadNotes) { this.uploadNotes = uploadNotes; }
    public String getFlowStage() { return flowStage; }
    public void setFlowStage(String flowStage) { this.flowStage = flowStage; }
    public String getPurchasableStatus() { return purchasableStatus; }
    public void setPurchasableStatus(String purchasableStatus) { this.purchasableStatus = purchasableStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
