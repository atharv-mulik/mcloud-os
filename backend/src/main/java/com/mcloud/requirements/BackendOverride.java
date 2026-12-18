package com.mcloud.requirements;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "backend_overrides")
public class BackendOverride {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(name = "design_requirement_id")
    private UUID designRequirementId;

    @Column(name = "field_name", nullable = false, length = 80)
    private String fieldName;

    @Column(name = "prior_value", columnDefinition = "text")
    private String priorValue;

    @Column(name = "new_value", columnDefinition = "text")
    private String newValue;

    @Column(name = "actor_user_id", nullable = false)
    private UUID actorUserId;

    @Column(name = "actor_name", nullable = false, length = 160)
    private String actorName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public UUID getDesignRequirementId() { return designRequirementId; }
    public void setDesignRequirementId(UUID designRequirementId) { this.designRequirementId = designRequirementId; }
    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }
    public String getPriorValue() { return priorValue; }
    public void setPriorValue(String priorValue) { this.priorValue = priorValue; }
    public String getNewValue() { return newValue; }
    public void setNewValue(String newValue) { this.newValue = newValue; }
    public UUID getActorUserId() { return actorUserId; }
    public void setActorUserId(UUID actorUserId) { this.actorUserId = actorUserId; }
    public String getActorName() { return actorName; }
    public void setActorName(String actorName) { this.actorName = actorName; }
    public Instant getCreatedAt() { return createdAt; }
}
