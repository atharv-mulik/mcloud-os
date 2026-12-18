package com.mcloud.requirements;

import com.mcloud.cad.Drawing;
import com.mcloud.cad.DrawingRepository;
import com.mcloud.common.ApiException;
import com.mcloud.project.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class RequirementsService {

    private final DesignRequirementRepository requirementRepository;
    private final DrawingRepository drawingRepository;
    private final ProjectService projectService;

    public RequirementsService(DesignRequirementRepository requirementRepository,
                               DrawingRepository drawingRepository,
                               ProjectService projectService) {
        this.requirementRepository = requirementRepository;
        this.drawingRepository = drawingRepository;
        this.projectService = projectService;
    }

    public List<DesignRequirement> listForProject(UUID projectId) {
        projectService.getAuthorizedProject(projectId);
        return requirementRepository.findByProjectIdOrderByUpdatedAtAsc(projectId);
    }

    @Transactional
    public DesignRequirement updateDesign(UUID projectId, UUID designId, RequirementsDtos.UpdateDesignRequest req) {
        projectService.getAuthorizedProject(projectId);
        DesignRequirement dr = requirementRepository.findById(designId)
                .filter(d -> d.getProjectId().equals(projectId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DESIGN_NOT_FOUND", "Design requirement not found."));

        Drawing dwg = dr.getDrawingId() != null ? drawingRepository.findById(dr.getDrawingId()).orElse(null) : null;

        if (req.partName() != null) dr.setPartName(req.partName());
        if (req.partNumber() != null) dr.setPartNumber(req.partNumber());
        if (req.revision() != null) dr.setRevision(req.revision());
        if (req.material() != null) {
            dr.setMaterial(req.material());
            dr.getSourceMap().put("material", resolveSource(req.material(), dwg != null ? dwg.getExtractedMaterial() : null));
        }
        if (req.materialGrade() != null) dr.setMaterialGrade(req.materialGrade());
        if (req.colour() != null) {
            dr.setColour(req.colour());
            dr.getSourceMap().put("colour", "CUSTOMER_ENTRY");
        }
        if (req.pmsCode() != null) dr.setPmsCode(req.pmsCode());
        if (req.finish() != null) {
            dr.setFinish(req.finish());
            dr.getSourceMap().put("finish", resolveSource(req.finish(), dwg != null ? dwg.getExtractedFinish() : null));
        }
        if (req.customFinish() != null) dr.setCustomFinish(req.customFinish());
        if (req.texture() != null) dr.setTexture(req.texture());
        if (req.tolerance() != null) {
            dr.setTolerance(req.tolerance());
            dr.getSourceMap().put("tolerance", resolveSource(req.tolerance(), dwg != null ? dwg.getExtractedTolerance() : null));
        }
        if (req.criticalDimensions() != null) dr.setCriticalDimensions(req.criticalDimensions());
        if (req.inspection() != null) {
            dr.setInspection(req.inspection());
            dr.getSourceMap().put("inspection", resolveSource(req.inspection(), dwg != null ? dwg.getExtractedInspection() : null));
        }
        if (req.customInspection() != null) dr.setCustomInspection(req.customInspection());
        if (req.inspectionNotes() != null) dr.setInspectionNotes(req.inspectionNotes());
        if (req.toolLife() != null) {
            dr.setToolLife(req.toolLife());
            dr.getSourceMap().put("toolLife", "CUSTOMER_ENTRY");
        }
        if (req.familyMoldAllowed() != null) dr.setFamilyMoldAllowed(req.familyMoldAllowed());
        if (req.gatingRestrictions() != null) dr.setGatingRestrictions(req.gatingRestrictions());
        if (req.leadTime() != null) dr.setLeadTime(req.leadTime());
        if (req.qty1() != null) dr.setQty1(req.qty1());
        if (req.qty2() != null) dr.setQty2(req.qty2());
        if (req.qty3() != null) dr.setQty3(req.qty3());

        dr.setUpdatedAt(Instant.now());
        return requirementRepository.save(dr);
    }

    @Transactional
    public List<DesignRequirement> applySharedDefaults(UUID projectId, RequirementsDtos.SharedDefaultsRequest req) {
        projectService.getAuthorizedProject(projectId);
        List<DesignRequirement> list = requirementRepository.findByProjectIdOrderByUpdatedAtAsc(projectId);

        for (DesignRequirement dr : list) {
            if (req.targetDesignIds() != null && !req.targetDesignIds().isEmpty()
                    && !req.targetDesignIds().contains(dr.getId())) {
                continue;
            }
            if (req.material() != null) dr.setMaterial(req.material());
            if (req.colour() != null) dr.setColour(req.colour());
            if (req.finish() != null) dr.setFinish(req.finish());
            if (req.tolerance() != null) dr.setTolerance(req.tolerance());
            if (req.toolLife() != null) dr.setToolLife(req.toolLife());
            if (req.familyMoldAllowed() != null) dr.setFamilyMoldAllowed(req.familyMoldAllowed());
            if (req.gatingRestrictions() != null) dr.setGatingRestrictions(req.gatingRestrictions());
            if (req.leadTime() != null) dr.setLeadTime(req.leadTime());
            if (req.qty1() != null) dr.setQty1(req.qty1());
            if (req.qty2() != null) dr.setQty2(req.qty2());
            if (req.qty3() != null) dr.setQty3(req.qty3());
            dr.setUpdatedAt(Instant.now());
        }
        return requirementRepository.saveAll(list);
    }

    private String resolveSource(String newVal, String drawingVal) {
        if (drawingVal == null || drawingVal.isBlank()) {
            return "CUSTOMER_ENTRY";
        }
        return Objects.equals(newVal.trim(), drawingVal.trim()) ? "AI_EXTRACTED" : "CUSTOMER_MANUAL_EDIT";
    }
}
