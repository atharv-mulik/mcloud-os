package com.mcloud.rfq;

import com.mcloud.audit.AuditService;
import com.mcloud.auth.*;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.crm.CrmRecord;
import com.mcloud.crm.CrmRecordRepository;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.project.ProjectService;
import com.mcloud.requirements.DesignRequirement;
import com.mcloud.requirements.DesignRequirementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RfqService {

    private final RfqRepository rfqRepository;
    private final ProjectRepository projectRepository;
    private final ProjectService projectService;
    private final DesignRequirementRepository requirementRepository;
    private final CrmRecordRepository crmRecordRepository;
    private final AccountRepository accountRepository;
    private final ContactRepository contactRepository;
    private final SequenceGeneratorService sequenceGenerator;
    private final AuditService auditService;

    public RfqService(RfqRepository rfqRepository,
                      ProjectRepository projectRepository,
                      ProjectService projectService,
                      DesignRequirementRepository requirementRepository,
                      CrmRecordRepository crmRecordRepository,
                      AccountRepository accountRepository,
                      ContactRepository contactRepository,
                      SequenceGeneratorService sequenceGenerator,
                      AuditService auditService) {
        this.rfqRepository = rfqRepository;
        this.projectRepository = projectRepository;
        this.projectService = projectService;
        this.requirementRepository = requirementRepository;
        this.crmRecordRepository = crmRecordRepository;
        this.accountRepository = accountRepository;
        this.contactRepository = contactRepository;
        this.sequenceGenerator = sequenceGenerator;
        this.auditService = auditService;
    }

    @Transactional
    public RfqDtos.RfqSummaryResponse submitRfq(UUID projectId, AuthenticatedUser user) {
        Project project = projectService.getAuthorizedProject(projectId);
        if (!user.role().isInternalStaff()) {
            project.setRfqOrigin("CUSTOMER_DRIVEN");
            project.setRfqOriginSource("Front-facing Customer PUP");
        }
        project.setFlowStage("Sales Review");
        project.setUpdatedAt(Instant.now());
        projectRepository.save(project);

        Rfq rfq = rfqRepository.findByProjectId(projectId).orElseGet(() -> {
            Rfq r = new Rfq();
            r.setRfqCode(sequenceGenerator.nextRfqCode());
            r.setProjectId(projectId);
            return r;
        });
        rfq.setStatus("Submitted");
        rfq.setQueueStatus("New RFQ");
        rfq.setStage("Sales Review");
        rfq.setSalesReviewStatus("Pending");
        rfq.setSubmittedAt(Instant.now());
        rfq = rfqRepository.save(rfq);

        upsertCrmForRfq(project);

        auditService.record("RFQ", rfq.getId(), "SUBMIT_RFQ", user.userId(), user.email(),
                null, Map.of("rfqCode", rfq.getRfqCode(), "projectId", projectId.toString()));
        return toSummary(rfq, project);
    }

    @Transactional
    public RfqDtos.RfqSummaryResponse requestFinalEngineeringReview(UUID projectId, AuthenticatedUser user) {
        Project project = projectService.getAuthorizedProject(projectId);
        project.setFlowStage("Final Engineering Review");
        project.setPurchasableStatus("Pending Final Engineering Review");
        project.setUpdatedAt(Instant.now());
        projectRepository.save(project);

        Rfq rfq = rfqRepository.findByProjectId(projectId).orElseGet(() -> {
            Rfq r = new Rfq();
            r.setRfqCode(sequenceGenerator.nextRfqCode());
            r.setProjectId(projectId);
            return r;
        });
        rfq.setStatus("Submitted");
        rfq.setQueueStatus("New RFQ");
        rfq.setStage("Final Engineering Review");
        rfq.setSalesReviewStatus("Pending");
        rfq = rfqRepository.save(rfq);

        upsertCrmForRfq(project);
        return toSummary(rfq, project);
    }

    public List<RfqDtos.CustomerProjectRow> listCustomerRfqs(AuthenticatedUser user) {
        List<Project> projects = user.role().isInternalStaff()
                ? projectRepository.findAllByOrderByCreatedAtDesc()
                : projectRepository.findByAccountIdOrderByCreatedAtDesc(user.accountId());

        return projects.stream().map(p -> {
            Rfq rfq = rfqRepository.findByProjectId(p.getId()).orElse(null);
            return new RfqDtos.CustomerProjectRow(
                    p.getId(),
                    rfq != null ? rfq.getRfqCode() : p.getProjectCode(),
                    p.getProjectCode(),
                    p.getRfqOrigin(),
                    p.getTargetProcess(),
                    p.getQuotePath(),
                    rfq != null ? rfq.getSalesReviewStatus() : "Draft",
                    rfq != null ? ("Complete".equals(rfq.getSalesReviewStatus()) ? "Complete" : "Pending") : "Draft",
                    p.getFlowStage()
            );
        }).toList();
    }

    private void upsertCrmForRfq(Project project) {
        Account account = accountRepository.findById(project.getAccountId()).orElse(null);
        Contact contact = project.getPrimaryContactId() != null
                ? contactRepository.findById(project.getPrimaryContactId()).orElse(null)
                : null;

        CrmRecord crm = crmRecordRepository.findByProjectId(project.getId()).orElseGet(() -> {
            CrmRecord c = new CrmRecord();
            c.setQuoteId(sequenceGenerator.nextCrmQuoteId());
            c.setProjectId(project.getId());
            return c;
        });
        crm.setAccountId(project.getAccountId());
        crm.setContactId(project.getPrimaryContactId());
        crm.setRecordType("Opportunity");
        crm.setCustomerName(contact != null ? contact.getFullName() : "Customer");
        crm.setCompany(account != null ? account.getCompanyName() : "Unknown");
        crm.setEmail(contact != null ? contact.getEmail() : "");
        crm.setProcess(project.getTargetProcess());
        crm.setStatus("New RFQ");
        crm.setStage("New Lead");
        crm.setRoute("sales");
        crm.setNextFollowUp(LocalDate.now());
        crm.setRfqOrigin(project.getRfqOrigin());
        crm.setRfqOriginSource(project.getRfqOriginSource());
        crmRecordRepository.save(crm);
    }

    public RfqDtos.RfqSummaryResponse toSummary(Rfq rfq, Project project) {
        List<DesignRequirement> designs = requirementRepository.findByProjectIdOrderByUpdatedAtAsc(project.getId());
        DesignRequirement first = designs.isEmpty() ? null : designs.get(0);
        Account account = accountRepository.findById(project.getAccountId()).orElse(null);
        Contact contact = project.getPrimaryContactId() != null
                ? contactRepository.findById(project.getPrimaryContactId()).orElse(null)
                : null;

        return new RfqDtos.RfqSummaryResponse(
                rfq != null ? rfq.getRfqCode() : "DRAFT",
                project.getId(),
                project.getProjectCode(),
                contact != null ? contact.getFullName() : "",
                account != null ? account.getCompanyName() : "",
                project.getTargetProcess(),
                project.getQuotePath(),
                first != null ? first.getPartName() : "",
                first != null ? first.getPartNumber() : "",
                first != null ? first.getRevision() : "",
                first != null ? first.getMaterial() : "",
                first != null ? first.getFinish() : "",
                first != null ? first.getTolerance() : "",
                first != null ? first.getQty1() : 1000,
                designs.size(),
                project.getRfqOriginSource(),
                rfq != null ? rfq.getSalesReviewStatus() : "Pending",
                rfq != null ? rfq.getStatus() : "Draft"
        );
    }
}
