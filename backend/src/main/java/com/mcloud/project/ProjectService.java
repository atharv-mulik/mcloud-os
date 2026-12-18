package com.mcloud.project;

import com.mcloud.audit.AuditService;
import com.mcloud.auth.*;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ProjectService {

    private static final Set<String> FORMING_PROCESSES = Set.of(
            "Vacuum Forming", "Thermoforming", "Blow Molding",
            "Rotational Molding", "Compression Molding", "Reaction Injection Molding"
    );

    private final ProjectRepository projectRepository;
    private final AccountRepository accountRepository;
    private final ContactRepository contactRepository;
    private final SequenceGeneratorService sequenceGenerator;
    private final AuditService auditService;

    public ProjectService(ProjectRepository projectRepository,
                          AccountRepository accountRepository,
                          ContactRepository contactRepository,
                          SequenceGeneratorService sequenceGenerator,
                          AuditService auditService) {
        this.projectRepository = projectRepository;
        this.accountRepository = accountRepository;
        this.contactRepository = contactRepository;
        this.sequenceGenerator = sequenceGenerator;
        this.auditService = auditService;
    }

    /**
     * Rule 6.8: Tooling asset inferred from target process.
     */
    public static String inferToolingAsset(String process) {
        if (process == null || process.isBlank()
                || "Extrusions".equalsIgnoreCase(process)
                || "Not sure yet".equalsIgnoreCase(process)) {
            return "Tool / Mold / Die";
        }
        if (FORMING_PROCESSES.contains(process)) {
            return "Forming Asset";
        }
        if (process.toLowerCase().contains("die cast")) {
            return "Die";
        }
        return "Mold";
    }

    @Transactional
    public ProjectDtos.ProjectSummary createProject(AuthenticatedUser user, ProjectDtos.CreateProjectRequest req) {
        UUID accountId = user.role().isInternalStaff() && req.accountId() != null
                ? req.accountId()
                : user.accountId();

        if (accountId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ACCOUNT_REQUIRED", "An accountId is required to create a project.");
        }
        SecurityUtils.requireAccountAccess(accountId);

        Project p = new Project();
        p.setProjectCode(sequenceGenerator.nextProjectCode());
        p.setAccountId(accountId);
        p.setPrimaryContactId(user.contactId());

        if (user.role().isInternalStaff()) {
            p.setRfqOrigin("SALES_DRIVEN");
            p.setRfqOriginSource("Back-end Sales PUP / Solutions Engineering");
        } else {
            p.setRfqOrigin("CUSTOMER_DRIVEN");
            p.setRfqOriginSource("Front-facing Customer PUP");
        }

        String process = (req.targetProcess() != null && !req.targetProcess().isBlank())
                ? req.targetProcess()
                : "Injection Molding";
        p.setTargetProcess(process);
        p.setInferredToolingAsset(inferToolingAsset(process));

        applyPath(p, req.quotePath(), null);
        p.setComplexity(req.complexity() != null ? req.complexity() : "MEDIUM");
        p.setEndUseDescription(req.endUseDescription());

        p = projectRepository.save(p);
        auditService.record("PROJECT", p.getId(), "CREATE", user.userId(), user.email(), null,
                Map.of("projectCode", p.getProjectCode(), "process", process, "origin", p.getRfqOrigin()));
        return toSummary(p);
    }

    @Transactional
    public ProjectDtos.ProjectSummary updateBasics(UUID projectId, AuthenticatedUser user, ProjectDtos.UpdateBasicsRequest req) {
        Project p = getAuthorizedProject(projectId);
        if (req.targetProcess() != null) {
            p.setTargetProcess(req.targetProcess());
            p.setInferredToolingAsset(inferToolingAsset(req.targetProcess()));
        }
        if (req.quotePath() != null || req.engineeringHelpRequested() != null) {
            applyPath(p, req.quotePath(), req.engineeringHelpRequested());
        }
        if (req.complexity() != null) {
            p.setComplexity(req.complexity());
        }
        if (req.endUseDescription() != null) {
            p.setEndUseDescription(req.endUseDescription());
        }
        p.setUpdatedAt(Instant.now());
        p = projectRepository.save(p);
        return toSummary(p);
    }

    public List<ProjectDtos.ProjectSummary> listProjects(AuthenticatedUser user) {
        List<Project> list = user.role().isInternalStaff()
                ? projectRepository.findAllByOrderByCreatedAtDesc()
                : projectRepository.findByAccountIdOrderByCreatedAtDesc(user.accountId());
        return list.stream().map(this::toSummary).toList();
    }

    public ProjectDtos.ProjectSummary getProject(UUID projectId) {
        return toSummary(getAuthorizedProject(projectId));
    }

    public Project getAuthorizedProject(UUID projectId) {
        Project p = projectRepository.findById(projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "Project not found."));
        SecurityUtils.requireAccountAccess(p.getAccountId());
        return p;
    }

    private void applyPath(Project p, String requestedPath, Boolean engFlag) {
        if ("ENGINEERING".equalsIgnoreCase(requestedPath) || "Talk to Engineering".equalsIgnoreCase(requestedPath)) {
            p.setQuotePath("GUIDED");
            p.setEngineeringHelpRequested(true);
        } else if ("INSTANT".equalsIgnoreCase(requestedPath) || "Instant Quote".equalsIgnoreCase(requestedPath)) {
            p.setQuotePath("INSTANT");
            p.setEngineeringHelpRequested(Boolean.TRUE.equals(engFlag));
        } else {
            p.setQuotePath("GUIDED");
            if (engFlag != null) {
                p.setEngineeringHelpRequested(engFlag);
            }
        }
    }

    public ProjectDtos.ProjectSummary toSummary(Project p) {
        Account account = accountRepository.findById(p.getAccountId()).orElse(null);
        Contact contact = p.getPrimaryContactId() != null
                ? contactRepository.findById(p.getPrimaryContactId()).orElse(null)
                : null;
        return new ProjectDtos.ProjectSummary(
                p.getId(),
                p.getProjectCode(),
                p.getAccountId(),
                account != null ? account.getCompanyName() : "",
                contact != null ? contact.getFullName() : "",
                contact != null ? contact.getEmail() : "",
                contact != null ? contact.getPhone() : "",
                p.getRfqOrigin(),
                p.getRfqOriginSource(),
                p.getTargetProcess(),
                p.getInferredToolingAsset(),
                p.getQuotePath(),
                p.isEngineeringHelpRequested(),
                p.getComplexity(),
                p.getEndUseDescription(),
                p.getFlowStage(),
                p.getPurchasableStatus(),
                p.getCreatedAt()
        );
    }
}
