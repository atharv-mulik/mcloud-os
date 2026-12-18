package com.mcloud.pm;

import com.mcloud.audit.CommunicationLog;
import com.mcloud.audit.CommunicationLogRepository;
import com.mcloud.auth.SecurityUtils;
import com.mcloud.common.ApiException;
import com.mcloud.crm.CrmRecordRepository;
import com.mcloud.dfm.ProjectStakeholder;
import com.mcloud.dfm.ProjectStakeholderRepository;
import com.mcloud.document.SupplierReleasePdfService;
import com.mcloud.order.Order;
import com.mcloud.order.OrderRepository;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.quote.QuoteLine;
import com.mcloud.quote.QuoteLineRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/pm")
@PreAuthorize("hasAnyRole('PROJECT_MANAGER', 'ADMIN')")
public class PmController {

    private final PmProjectRepository pmProjectRepository;
    private final PmReleaseLineRepository releaseLineRepository;
    private final PmIssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final OrderRepository orderRepository;
    private final QuoteLineRepository quoteLineRepository;
    private final ProjectStakeholderRepository stakeholderRepository;
    private final CommunicationLogRepository commLogRepository;
    private final CrmRecordRepository crmRecordRepository;
    private final SupplierReleasePdfService pdfService;

    public PmController(PmProjectRepository pmProjectRepository,
                        PmReleaseLineRepository releaseLineRepository,
                        PmIssueRepository issueRepository,
                        ProjectRepository projectRepository,
                        OrderRepository orderRepository,
                        QuoteLineRepository quoteLineRepository,
                        ProjectStakeholderRepository stakeholderRepository,
                        CommunicationLogRepository commLogRepository,
                        CrmRecordRepository crmRecordRepository,
                        SupplierReleasePdfService pdfService) {
        this.pmProjectRepository = pmProjectRepository;
        this.releaseLineRepository = releaseLineRepository;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.orderRepository = orderRepository;
        this.quoteLineRepository = quoteLineRepository;
        this.stakeholderRepository = stakeholderRepository;
        this.commLogRepository = commLogRepository;
        this.crmRecordRepository = crmRecordRepository;
        this.pdfService = pdfService;
    }

    @GetMapping("/projects")
    public List<PmProject> listPmProjects() {
        return pmProjectRepository.findAllByOrderByUpdatedAtDesc();
    }

    @GetMapping("/projects/{projectId}")
    public Map<String, Object> getWorkspace(@PathVariable UUID projectId) {
        PmProject pm = pmProjectRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PM_PROJECT_NOT_FOUND", "PM project not found. Activate order first."));
        Project project = projectRepository.findById(projectId).orElseThrow();
        Order order = orderRepository.findById(pm.getOrderId()).orElseThrow();
        List<PmReleaseLine> releaseLines = releaseLineRepository.findByPmProjectId(pm.getId());
        Map<UUID, QuoteLine> qlMap = quoteLineRepository.findAllById(
                releaseLines.stream().map(PmReleaseLine::getQuoteLineId).toList()
        ).stream().collect(Collectors.toMap(QuoteLine::getId, Function.identity()));

        List<Map<String, Object>> lineRows = releaseLines.stream().map(rl -> {
            QuoteLine ql = qlMap.get(rl.getQuoteLineId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("releaseLineId", rl.getId());
            m.put("quoteLineId", rl.getQuoteLineId());
            m.put("process", ql != null ? ql.getProcess() : "");
            m.put("fileName", ql != null ? ql.getFileName() : "");
            m.put("revision", ql != null ? ql.getRevision() : "");
            m.put("material", ql != null ? ql.getMaterial() : "");
            m.put("finish", ql != null ? ql.getFinish() : "");
            m.put("toolSteel", ql != null ? ql.getToolSteel() : "");
            m.put("cavitation", ql != null ? ql.getCavitation() : 1);
            m.put("leadTime", ql != null ? ql.getLeadTime() : "");
            m.put("toolingCogs", rl.getToolingCogs());
            m.put("orderedQty", rl.getOrderedQty());
            return m;
        }).toList();

        return Map.of(
                "pmProject", pm,
                "project", project,
                "order", order,
                "releaseLines", lineRows,
                "issues", issueRepository.findByPmProjectIdOrderByCreatedAtDesc(pm.getId()),
                "stakeholders", stakeholderRepository.findByProjectIdOrderByInvitedAtAsc(projectId),
                "communications", commLogRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
        );
    }

    public record UpdateReleaseRequest(
            String customSupplierName,
            String shipToOption,
            String shippingMethod,
            String shippingAccount,
            LocalDate startDate,
            LocalDate shipDate,
            String pmNotes,
            UUID releaseLineId,
            BigDecimal toolingCogs
    ) {}

    @PutMapping("/projects/{projectId}/release")
    @Transactional
    public PmProject updateRelease(@PathVariable UUID projectId, @RequestBody UpdateReleaseRequest req) {
        PmProject pm = pmProjectRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PM_PROJECT_NOT_FOUND", "PM project not found."));
        if (req.customSupplierName() != null) pm.setCustomSupplierName(req.customSupplierName());
        if (req.shipToOption() != null) pm.setShipToOption(req.shipToOption());
        if (req.shippingMethod() != null) pm.setShippingMethod(req.shippingMethod());
        if (req.shippingAccount() != null) pm.setShippingAccount(req.shippingAccount());
        if (req.startDate() != null) pm.setStartDate(req.startDate());
        if (req.shipDate() != null) pm.setShipDate(req.shipDate());
        if (req.pmNotes() != null) pm.setPmNotes(req.pmNotes());
        pm.setUpdatedAt(Instant.now());
        pm = pmProjectRepository.save(pm);

        // FR-PM-05: Update supplier tooling COGS only (never production COGS)
        if (req.releaseLineId() != null && req.toolingCogs() != null) {
            releaseLineRepository.findById(req.releaseLineId()).ifPresent(rl -> {
                rl.setToolingCogs(req.toolingCogs());
                releaseLineRepository.save(rl);
            });
        }
        return pm;
    }

    @PutMapping("/projects/{projectId}/shipping")
    @Transactional
    public PmProject updateShipping(@PathVariable UUID projectId, @RequestBody Map<String, String> payload) {
        PmProject pm = pmProjectRepository.findByProjectId(projectId).orElseThrow();
        if (payload.containsKey("shipmentStatus")) pm.setShipmentStatus(payload.get("shipmentStatus"));
        if (payload.containsKey("carrier")) pm.setCarrier(payload.get("carrier"));
        if (payload.containsKey("trackingNumber")) pm.setTrackingNumber(payload.get("trackingNumber"));
        if (payload.containsKey("deliveryTerms")) pm.setDeliveryTerms(payload.get("deliveryTerms"));
        pm.setUpdatedAt(Instant.now());
        pm = pmProjectRepository.save(pm);

        if ("In transit".equalsIgnoreCase(pm.getShipmentStatus()) || "Delivered".equalsIgnoreCase(pm.getShipmentStatus())) {
            crmRecordRepository.findByProjectId(projectId).ifPresent(crm -> {
                crm.setStage("Shipped");
                crmRecordRepository.save(crm);
            });
        }
        return pm;
    }

    @PutMapping("/projects/{projectId}/quality")
    @Transactional
    public PmProject updateQuality(@PathVariable UUID projectId, @RequestBody Map<String, String> payload) {
        PmProject pm = pmProjectRepository.findByProjectId(projectId).orElseThrow();
        if (payload.containsKey("qualityStatus")) pm.setQualityStatus(payload.get("qualityStatus"));
        if (payload.containsKey("inspectionPlan")) pm.setInspectionPlan(payload.get("inspectionPlan"));
        if (payload.containsKey("complianceSpec")) pm.setComplianceSpec(payload.get("complianceSpec"));
        if (payload.containsKey("toleranceBaseline")) pm.setToleranceBaseline(payload.get("toleranceBaseline"));
        pm.setUpdatedAt(Instant.now());
        return pmProjectRepository.save(pm);
    }

    @PostMapping("/projects/{projectId}/issues")
    @Transactional
    public PmIssue createIssue(@PathVariable UUID projectId, @RequestBody Map<String, String> payload) {
        PmProject pm = pmProjectRepository.findByProjectId(projectId).orElseThrow();
        PmIssue issue = new PmIssue();
        issue.setPmProjectId(pm.getId());
        issue.setTitle(payload.getOrDefault("title", "Production Issue"));
        issue.setStatus(payload.getOrDefault("status", "OPEN"));
        issue.setOwnerUserId(SecurityUtils.currentUser().userId());
        issue.setNotes(payload.getOrDefault("notes", ""));
        return issueRepository.save(issue);
    }

    @PatchMapping("/issues/{issueId}")
    @Transactional
    public PmIssue updateIssue(@PathVariable UUID issueId, @RequestBody Map<String, String> payload) {
        PmIssue issue = issueRepository.findById(issueId).orElseThrow();
        if (payload.containsKey("status")) {
            issue.setStatus(payload.get("status"));
            if ("RESOLVED".equalsIgnoreCase(issue.getStatus()) || "CLOSED".equalsIgnoreCase(issue.getStatus())) {
                issue.setResolvedAt(Instant.now());
            }
        }
        if (payload.containsKey("notes")) issue.setNotes(payload.get("notes"));
        return issueRepository.save(issue);
    }

    @PutMapping("/projects/{projectId}/contacts/{stakeholderId}")
    @Transactional
    public ProjectStakeholder updateContactRole(@PathVariable UUID projectId,
                                                @PathVariable UUID stakeholderId,
                                                @RequestBody Map<String, Boolean> payload) {
        ProjectStakeholder s = stakeholderRepository.findById(stakeholderId).orElseThrow();
        if (Boolean.TRUE.equals(payload.get("primaryPmContact"))) {
            stakeholderRepository.findByProjectIdOrderByInvitedAtAsc(projectId).forEach(other -> {
                other.setPrimaryPmContact(false);
                stakeholderRepository.save(other);
            });
            s.setPrimaryPmContact(true);
        }
        if (payload.containsKey("ccPmContact")) {
            s.setCcPmContact(payload.get("ccPmContact"));
        }
        return stakeholderRepository.save(s);
    }

    @GetMapping("/projects/{projectId}/documents/{type}")
    public ResponseEntity<byte[]> downloadDocument(@PathVariable UUID projectId, @PathVariable String type) {
        PmProject pm = pmProjectRepository.findByProjectId(projectId).orElseThrow();
        Project project = projectRepository.findById(projectId).orElseThrow();
        Order order = orderRepository.findById(pm.getOrderId()).orElseThrow();
        List<PmReleaseLine> releaseLines = releaseLineRepository.findByPmProjectId(pm.getId());
        Map<UUID, QuoteLine> qlMap = quoteLineRepository.findAllById(
                releaseLines.stream().map(PmReleaseLine::getQuoteLineId).toList()
        ).stream().collect(Collectors.toMap(QuoteLine::getId, Function.identity()));

        String pmName = SecurityUtils.currentUser().email();
        String shipTo = String.valueOf(order.getShipToJson());

        byte[] pdf = switch (type.toUpperCase()) {
            case "WORK_ORDER" -> pdfService.generateWorkOrder(project.getProjectCode(), pm, releaseLines, qlMap, pmName);
            case "PACKING_SLIP" -> pdfService.generatePackingSlip(project.getProjectCode(), pm, releaseLines, qlMap, shipTo);
            default -> pdfService.generateReleasePackage(project.getProjectCode(), pm, releaseLines, qlMap, pmName, shipTo);
        };

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + project.getProjectCode() + "_" + type + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
