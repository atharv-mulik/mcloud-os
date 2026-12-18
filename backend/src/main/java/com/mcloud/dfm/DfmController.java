package com.mcloud.dfm;

import com.mcloud.audit.AuditService;
import com.mcloud.audit.CommunicationLog;
import com.mcloud.audit.CommunicationLogRepository;
import com.mcloud.auth.AuthenticatedUser;
import com.mcloud.auth.Role;
import com.mcloud.auth.SecurityUtils;
import com.mcloud.common.ApiException;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.project.ProjectService;
import com.mcloud.quote.Quote;
import com.mcloud.quote.QuoteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects/{projectId}")
public class DfmController {

    public record DfmTopic(String key, String title, String finding, String recommendation) {}

    private static final List<DfmTopic> DFM_TOPICS = List.of(
            new DfmTopic("overview", "DFM Overview", "Part geometry evaluated for production moldability.", "Confirm parting line and cosmetic surfaces."),
            new DfmTopic("dimensions", "Dimensions, Volume & Mass", "Bounding box and nominal shot weight verified.", "Confirm critical datums on 2D drawing."),
            new DfmTopic("wall_thickness", "Wall Thickness & Sink Risk", "Nominal wall 2.2 mm; localized boss thickening.", "Core out bosses to <= 60% nominal wall."),
            new DfmTopic("weld_lines", "Weld Line Analysis", "Minor weld line near mounting aperture.", "Position gate to push weld line to non-cosmetic rib."),
            new DfmTopic("parting_line", "Parting Line & Ejection", "Flat perimeter parting line; 8 ejector pins.", "Keep ejector pins on internal ribs."),
            new DfmTopic("gating", "Gating Strategy", "Sub-gate recommended for automated degating.", "Confirm no cosmetic interference at gate vestige."),
            new DfmTopic("draft", "Draft Analysis", "1.5 deg external draft; 0.5 deg on inner ribs.", "Add 1.0 deg draft on textured surfaces."),
            new DfmTopic("filling", "Filling & Confidence", "Balanced fill at 85 MPa injection pressure.", "High fill confidence with standard PC/ABS."),
            new DfmTopic("solidification", "Solidification / Ejection Time", "Estimated cycle time 24 seconds.", "Conformal cooling not required.")
    );

    private final ProjectService projectService;
    private final ProjectRepository projectRepository;
    private final ProjectStakeholderRepository stakeholderRepository;
    private final FinalDfmRepository finalDfmRepository;
    private final DfmCommentRepository commentRepository;
    private final CommunicationLogRepository commLogRepository;
    private final QuoteRepository quoteRepository;
    private final AuditService auditService;

    public DfmController(ProjectService projectService,
                         ProjectRepository projectRepository,
                         ProjectStakeholderRepository stakeholderRepository,
                         FinalDfmRepository finalDfmRepository,
                         DfmCommentRepository commentRepository,
                         CommunicationLogRepository commLogRepository,
                         QuoteRepository quoteRepository,
                         AuditService auditService) {
        this.projectService = projectService;
        this.projectRepository = projectRepository;
        this.stakeholderRepository = stakeholderRepository;
        this.finalDfmRepository = finalDfmRepository;
        this.commentRepository = commentRepository;
        this.commLogRepository = commLogRepository;
        this.quoteRepository = quoteRepository;
        this.auditService = auditService;
    }

    @GetMapping("/dfm/state")
    public Map<String, Object> getDfmState(@PathVariable UUID projectId) {
        Project project = projectService.getAuthorizedProject(projectId);
        FinalDfm finalDfm = finalDfmRepository.findByProjectId(projectId).orElse(null);
        List<ProjectStakeholder> stakeholders = stakeholderRepository.findByProjectIdOrderByInvitedAtAsc(projectId);
        List<DfmComment> comments = commentRepository.findByProjectIdOrderByCreatedAtAsc(projectId);
        return Map.of(
                "topics", DFM_TOPICS,
                "finalDfm", finalDfm != null ? finalDfm : Map.of("accepted", false),
                "stakeholders", stakeholders,
                "comments", comments,
                "purchasableStatus", project.getPurchasableStatus()
        );
    }

    public record InviteStakeholderRequest(String name, String email, String role, String rights) {}

    @PostMapping("/stakeholders")
    @Transactional
    public ProjectStakeholder inviteStakeholder(@PathVariable UUID projectId,
                                                @RequestBody InviteStakeholderRequest req) {
        projectService.getAuthorizedProject(projectId);
        AuthenticatedUser user = SecurityUtils.currentUser();
        ProjectStakeholder s = new ProjectStakeholder();
        s.setProjectId(projectId);
        s.setName(req.name());
        s.setEmail(req.email());
        s.setRole(req.role());
        s.setRights(req.rights() != null ? req.rights() : "EDITOR");
        s = stakeholderRepository.save(s);

        CommunicationLog log = new CommunicationLog();
        log.setProjectId(projectId);
        log.setChannel("EMAIL");
        log.setSubject("Stakeholder Invitation — MCLOUD DFM Review");
        log.setAudience(req.email());
        log.setBody("Invited " + req.name() + " (" + s.getRights() + ")");
        log.setSentByUserId(user.userId());
        commLogRepository.save(log);
        return s;
    }

    @DeleteMapping("/stakeholders/{stakeholderId}")
    @Transactional
    public void removeStakeholder(@PathVariable UUID projectId, @PathVariable UUID stakeholderId) {
        projectService.getAuthorizedProject(projectId);
        stakeholderRepository.deleteById(stakeholderId);
    }

    @PostMapping("/stakeholders/email-all")
    @Transactional
    public CommunicationLog emailAllStakeholders(@PathVariable UUID projectId,
                                                 @RequestBody Map<String, String> payload) {
        projectService.getAuthorizedProject(projectId);
        AuthenticatedUser user = SecurityUtils.currentUser();
        List<ProjectStakeholder> list = stakeholderRepository.findByProjectIdOrderByInvitedAtAsc(projectId);
        String audience = list.stream().map(ProjectStakeholder::getEmail).reduce((a, b) -> a + ", " + b).orElse("none");

        CommunicationLog log = new CommunicationLog();
        log.setProjectId(projectId);
        log.setChannel("EMAIL");
        log.setSubject(payload.getOrDefault("subject", "DFM Review Update"));
        log.setAudience(audience);
        log.setBody(payload.getOrDefault("body", "Please review the latest DFM package."));
        log.setSentByUserId(user.userId());
        return commLogRepository.save(log);
    }

    @PostMapping("/dfm/comments")
    @Transactional
    public DfmComment addComment(@PathVariable UUID projectId, @RequestBody Map<String, String> payload) {
        projectService.getAuthorizedProject(projectId);
        AuthenticatedUser user = SecurityUtils.currentUser();
        if (user.role() == Role.CUSTOMER_APPROVER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "APPROVER_READ_ONLY", "Approvers cannot add comments.");
        }
        DfmComment c = new DfmComment();
        c.setProjectId(projectId);
        c.setAuthorUserId(user.userId());
        c.setAuthorName(user.email());
        c.setAuthorRights(user.role().isInternalStaff() ? "STAFF" : "EDITOR");
        c.setBody(payload.getOrDefault("body", ""));
        return commentRepository.save(c);
    }

    public record UploadFinalDfmRequest(String supplierName, String fileName, String s3Key) {}

    @PostMapping("/dfm/final/upload")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    @Transactional
    public FinalDfm uploadFinalDfm(@PathVariable UUID projectId, @RequestBody UploadFinalDfmRequest req) {
        Project project = projectService.getAuthorizedProject(projectId);
        AuthenticatedUser user = SecurityUtils.currentUser();
        FinalDfm dfm = finalDfmRepository.findByProjectId(projectId).orElseGet(() -> {
            FinalDfm d = new FinalDfm();
            d.setProjectId(projectId);
            return d;
        });
        dfm.setSupplierName(req.supplierName());
        dfm.setFileName(req.fileName());
        dfm.setS3Key(req.s3Key() != null ? req.s3Key() : "dfm/" + projectId + "/" + req.fileName());
        dfm.setUploadedByUserId(user.userId());
        dfm.setUploadedAt(Instant.now());
        dfm = finalDfmRepository.save(dfm);

        project.setFlowStage("Customer DFM Review");
        projectRepository.save(project);
        return dfm;
    }

    @PostMapping("/dfm/final/accept")
    @Transactional
    public Map<String, Object> acceptFinalDfm(@PathVariable UUID projectId) {
        Project project = projectService.getAuthorizedProject(projectId);
        AuthenticatedUser user = SecurityUtils.currentUser();
        FinalDfm dfm = finalDfmRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "FINAL_DFM_MISSING",
                        "Final DFM has not yet been uploaded by Solutions Engineering."));

        dfm.setAccepted(true);
        dfm.setAcceptedByUserId(user.userId());
        dfm.setAcceptedAt(Instant.now());
        finalDfmRepository.save(dfm);

        Quote quote = quoteRepository.findByProjectId(projectId).orElse(null);
        if (quote != null && quote.isFinalized()) {
            project.setPurchasableStatus("Purchasable");
            project.setFlowStage("Purchasable Quote");
            projectRepository.save(project);
        }

        auditService.record("FINAL_DFM", dfm.getId(), "ACCEPT", user.userId(), user.email(), null,
                Map.of("purchasableStatus", project.getPurchasableStatus()));

        return Map.of("accepted", true, "purchasableStatus", project.getPurchasableStatus());
    }
}
