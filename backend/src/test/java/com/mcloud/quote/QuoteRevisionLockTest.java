package com.mcloud.quote;

import com.mcloud.audit.AuditService;
import com.mcloud.auth.*;
import com.mcloud.cad.CadFileRepository;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.crm.CrmRecordRepository;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.project.ProjectService;
import com.mcloud.requirements.DesignRequirementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuoteRevisionLockTest {

    @Mock private QuoteRepository quoteRepository;
    @Mock private QuoteLineRepository lineRepository;
    @Mock private QuoteQtyBreakRepository breakRepository;
    @Mock private FamilyMoldGroupRepository familyRepository;
    @Mock private ZonosPackageRepository zonosRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectService projectService;
    @Mock private DesignRequirementRepository requirementRepository;
    @Mock private CadFileRepository cadFileRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private ContactRepository contactRepository;
    @Mock private CrmRecordRepository crmRecordRepository;
    @Mock private SequenceGeneratorService sequenceGenerator;
    @Mock private AuditService auditService;

    @Test
    void lockedQuoteRejectsEditsWith423AndUnlockIncrementsRevision() {
        QuoteService service = new QuoteService(
                quoteRepository, lineRepository, breakRepository, familyRepository, zonosRepository,
                projectRepository, projectService, requirementRepository, cadFileRepository,
                accountRepository, contactRepository, crmRecordRepository, sequenceGenerator, auditService
        );

        UUID quoteId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        Quote q = new Quote();
        q.setProjectId(projectId);
        q.setRevision(1);
        q.setLocked(true);

        Project p = new Project();
        p.setAccountId(UUID.randomUUID());

        when(quoteRepository.findById(quoteId)).thenReturn(Optional.of(q));
        when(projectService.getAuthorizedProject(projectId)).thenReturn(p);
        when(quoteRepository.save(any(Quote.class))).thenAnswer(inv -> inv.getArgument(0));

        var se = new AuthenticatedUser(UUID.randomUUID(), null, null, "se@printform.com", Role.SALES_ENGINEER);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.updateHeader(quoteId, new QuoteDtos.UpdateHeaderRequest(
                        null, null, "DDP", null, null, null, null, null
                ), se));
        assertEquals(HttpStatus.LOCKED, ex.getStatus());

        var unlocked = service.unlockNextRevision(quoteId, se);
        assertEquals(2, unlocked.quote().getRevision());
        assertFalse(unlocked.quote().isLocked());
    }
}
