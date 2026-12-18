package com.mcloud.sales;

import com.mcloud.auth.*;
import com.mcloud.common.ApiException;
import com.mcloud.crm.CrmRecordRepository;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.requirements.*;
import com.mcloud.rfq.Rfq;
import com.mcloud.rfq.RfqRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/sales")
@PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
public class SalesController {

    private final RfqRepository rfqRepository;
    private final ProjectRepository projectRepository;
    private final AccountRepository accountRepository;
    private final ContactRepository contactRepository;
    private final CrmRecordRepository crmRecordRepository;
    private final DesignRequirementRepository requirementRepository;
    private final BackendOverrideRepository overrideRepository;

    public SalesController(RfqRepository rfqRepository,
                           ProjectRepository projectRepository,
                           AccountRepository accountRepository,
                           ContactRepository contactRepository,
                           CrmRecordRepository crmRecordRepository,
                           DesignRequirementRepository requirementRepository,
                           BackendOverrideRepository overrideRepository) {
        this.rfqRepository = rfqRepository;
        this.projectRepository = projectRepository;
        this.accountRepository = accountRepository;
        this.contactRepository = contactRepository;
        this.crmRecordRepository = crmRecordRepository;
        this.requirementRepository = requirementRepository;
        this.overrideRepository = overrideRepository;
    }

    public record RfqQueueRow(
            UUID rfqId,
            UUID projectId,
            String rfqCode,
            String projectCode,
            String customerName,
            String companyName,
            String rfqOrigin,
            String rfqOriginSource,
            String process,
            String quotePath,
            boolean engineeringHelpRequested,
            String salesReviewStatus,
            String queueStatus,
            Instant submittedAt
    ) {}

    @GetMapping("/rfq-queue")
    public List<RfqQueueRow> listRfqQueue() {
        return rfqRepository.findAllByOrderBySubmittedAtDesc().stream().map(r -> {
            Project p = projectRepository.findById(r.getProjectId()).orElse(null);
            Account a = p != null ? accountRepository.findById(p.getAccountId()).orElse(null) : null;
            Contact c = p != null && p.getPrimaryContactId() != null
                    ? contactRepository.findById(p.getPrimaryContactId()).orElse(null) : null;
            return new RfqQueueRow(
                    r.getId(),
                    r.getProjectId(),
                    r.getRfqCode(),
                    p != null ? p.getProjectCode() : "",
                    c != null ? c.getFullName() : "",
                    a != null ? a.getCompanyName() : "",
                    p != null ? p.getRfqOrigin() : "CUSTOMER_DRIVEN",
                    p != null ? p.getRfqOriginSource() : "",
                    p != null ? p.getTargetProcess() : "",
                    p != null ? p.getQuotePath() : "GUIDED",
                    p != null && p.isEngineeringHelpRequested(),
                    r.getSalesReviewStatus(),
                    r.getQueueStatus(),
                    r.getSubmittedAt()
            );
        }).toList();
    }

    @PostMapping("/rfq-queue/{rfqId}/complete")
    @Transactional
    public Map<String, String> markComplete(@PathVariable UUID rfqId) {
        Rfq rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RFQ_NOT_FOUND", "RFQ not found."));
        rfq.setQueueStatus("In Review");
        rfq.setSalesReviewStatus("Complete");
        rfqRepository.save(rfq);

        crmRecordRepository.findByProjectId(rfq.getProjectId()).ifPresent(crm -> {
            crm.setStatus("Open Quote");
            crm.setStage("Qualified");
            crmRecordRepository.save(crm);
        });
        return Map.of("status", "Complete");
    }

    public record OverrideRequest(UUID designRequirementId, String fieldName, String newValue) {}

    @GetMapping("/projects/{projectId}/handoff-mapping")
    public Map<String, Object> getHandoffMapping(@PathVariable UUID projectId) {
        List<DesignRequirement> designs = requirementRepository.findByProjectIdOrderByUpdatedAtAsc(projectId);
        List<BackendOverride> overrides = overrideRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        return Map.of("designs", designs, "overrides", overrides);
    }

    @PostMapping("/projects/{projectId}/handoff-override")
    @Transactional
    public BackendOverride recordOverride(@PathVariable UUID projectId, @RequestBody OverrideRequest req) {
        var user = SecurityUtils.currentUser();
        DesignRequirement dr = requirementRepository.findById(req.designRequirementId())
                .filter(d -> d.getProjectId().equals(projectId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DESIGN_NOT_FOUND", "Design not found."));

        String prior = switch (req.fieldName()) {
            case "material" -> { String old = dr.getMaterial(); dr.setMaterial(req.newValue()); yield old; }
            case "finish" -> { String old = dr.getFinish(); dr.setFinish(req.newValue()); yield old; }
            case "tolerance" -> { String old = dr.getTolerance(); dr.setTolerance(req.newValue()); yield old; }
            case "inspection" -> { String old = dr.getInspection(); dr.setInspection(req.newValue()); yield old; }
            case "toolLife" -> { String old = dr.getToolLife(); dr.setToolLife(req.newValue()); yield old; }
            default -> "";
        };
        dr.getSourceMap().put(req.fieldName(), "SE_UPDATED");
        requirementRepository.save(dr);

        BackendOverride ov = new BackendOverride();
        ov.setProjectId(projectId);
        ov.setDesignRequirementId(dr.getId());
        ov.setFieldName(req.fieldName());
        ov.setPriorValue(prior);
        ov.setNewValue(req.newValue());
        ov.setActorUserId(user.userId());
        ov.setActorName(user.email());
        return overrideRepository.save(ov);
    }

    @PutMapping("/projects/{projectId}/guided-workspace")
    @Transactional
    public Map<String, Object> saveGuidedOptimisation(@PathVariable UUID projectId,
                                                      @RequestBody Map<String, Object> seOptimisation) {
        List<DesignRequirement> designs = requirementRepository.findByProjectIdOrderByUpdatedAtAsc(projectId);
        for (DesignRequirement dr : designs) {
            dr.setSeToolingOptimisation(seOptimisation);
            requirementRepository.save(dr);
        }
        return Map.of("status", "saved", "seToolingOptimisation", seOptimisation);
    }
}
