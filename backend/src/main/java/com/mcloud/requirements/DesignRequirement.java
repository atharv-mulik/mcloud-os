package com.mcloud.requirements;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "design_requirements")
public class DesignRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(name = "cad_file_id", nullable = false)
    private UUID cadFileId;

    @Column(name = "drawing_id")
    private UUID drawingId;

    @Column(name = "part_name", length = 200)
    private String partName;

    @Column(name = "part_number", length = 100)
    private String partNumber;

    @Column(length = 16)
    private String revision;

    @Column(length = 100)
    private String material;

    @Column(name = "material_grade", length = 120)
    private String materialGrade;

    @Column(length = 80)
    private String colour = "Black";

    @Column(name = "pms_code", length = 64)
    private String pmsCode;

    @Column(length = 80)
    private String finish;

    @Column(name = "custom_finish", length = 160)
    private String customFinish;

    @Column(length = 80)
    private String texture;

    @Column(length = 80)
    private String tolerance;

    @Column(name = "critical_dimensions", columnDefinition = "text")
    private String criticalDimensions;

    @Column(length = 100)
    private String inspection;

    @Column(name = "custom_inspection", length = 160)
    private String customInspection;

    @Column(name = "inspection_notes", columnDefinition = "text")
    private String inspectionNotes;

    @Column(name = "tool_life", length = 64)
    private String toolLife = "< 10k Parts";

    @Column(name = "family_mold_allowed")
    private Boolean familyMoldAllowed = false;

    @Column(name = "gating_restrictions", columnDefinition = "text")
    private String gatingRestrictions;

    @Column(name = "lead_time", length = 64)
    private String leadTime = "3-4 weeks for T1";

    @Column(name = "qty_1")
    private Integer qty1 = 1000;

    @Column(name = "qty_2")
    private Integer qty2 = 2500;

    @Column(name = "qty_3")
    private Integer qty3 = 10000;

    @Column(name = "ai_summary", columnDefinition = "text")
    private String aiSummary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "source_map", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> sourceMap = new HashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "se_tooling_optimisation", columnDefinition = "jsonb")
    private Map<String, Object> seToolingOptimisation = new HashMap<>();

    @Version
    private long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public UUID getCadFileId() { return cadFileId; }
    public void setCadFileId(UUID cadFileId) { this.cadFileId = cadFileId; }
    public UUID getDrawingId() { return drawingId; }
    public void setDrawingId(UUID drawingId) { this.drawingId = drawingId; }
    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }
    public String getPartNumber() { return partNumber; }
    public void setPartNumber(String partNumber) { this.partNumber = partNumber; }
    public String getRevision() { return revision; }
    public void setRevision(String revision) { this.revision = revision; }
    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }
    public String getMaterialGrade() { return materialGrade; }
    public void setMaterialGrade(String materialGrade) { this.materialGrade = materialGrade; }
    public String getColour() { return colour; }
    public void setColour(String colour) { this.colour = colour; }
    public String getPmsCode() { return pmsCode; }
    public void setPmsCode(String pmsCode) { this.pmsCode = pmsCode; }
    public String getFinish() { return finish; }
    public void setFinish(String finish) { this.finish = finish; }
    public String getCustomFinish() { return customFinish; }
    public void setCustomFinish(String customFinish) { this.customFinish = customFinish; }
    public String getTexture() { return texture; }
    public void setTexture(String texture) { this.texture = texture; }
    public String getTolerance() { return tolerance; }
    public void setTolerance(String tolerance) { this.tolerance = tolerance; }
    public String getCriticalDimensions() { return criticalDimensions; }
    public void setCriticalDimensions(String criticalDimensions) { this.criticalDimensions = criticalDimensions; }
    public String getInspection() { return inspection; }
    public void setInspection(String inspection) { this.inspection = inspection; }
    public String getCustomInspection() { return customInspection; }
    public void setCustomInspection(String customInspection) { this.customInspection = customInspection; }
    public String getInspectionNotes() { return inspectionNotes; }
    public void setInspectionNotes(String inspectionNotes) { this.inspectionNotes = inspectionNotes; }
    public String getToolLife() { return toolLife; }
    public void setToolLife(String toolLife) { this.toolLife = toolLife; }
    public Boolean getFamilyMoldAllowed() { return familyMoldAllowed; }
    public void setFamilyMoldAllowed(Boolean familyMoldAllowed) { this.familyMoldAllowed = familyMoldAllowed; }
    public String getGatingRestrictions() { return gatingRestrictions; }
    public void setGatingRestrictions(String gatingRestrictions) { this.gatingRestrictions = gatingRestrictions; }
    public String getLeadTime() { return leadTime; }
    public void setLeadTime(String leadTime) { this.leadTime = leadTime; }
    public Integer getQty1() { return qty1; }
    public void setQty1(Integer qty1) { this.qty1 = qty1; }
    public Integer getQty2() { return qty2; }
    public void setQty2(Integer qty2) { this.qty2 = qty2; }
    public Integer getQty3() { return qty3; }
    public void setQty3(Integer qty3) { this.qty3 = qty3; }
    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }
    public Map<String, String> getSourceMap() { return sourceMap; }
    public void setSourceMap(Map<String, String> sourceMap) { this.sourceMap = sourceMap; }
    public Map<String, Object> getSeToolingOptimisation() { return seToolingOptimisation; }
    public void setSeToolingOptimisation(Map<String, Object> seToolingOptimisation) { this.seToolingOptimisation = seToolingOptimisation; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
