package com.mcloud.project;

import com.mcloud.audit.AuditService;
import com.mcloud.auth.*;
import com.mcloud.common.SequenceGeneratorService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock private ProjectRepository projectRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private ContactRepository contactRepository;
    @Mock private SequenceGeneratorService sequenceGenerator;
    @Mock private AuditService auditService;

    @Test
    void inferToolingAssetMatchesRule68() {
        assertEquals("Mold", ProjectService.inferToolingAsset("Injection Molding"));
        assertEquals("Forming Asset", ProjectService.inferToolingAsset("Thermoforming"));
        assertEquals("Forming Asset", ProjectService.inferToolingAsset("Vacuum Forming"));
        assertEquals("Die", ProjectService.inferToolingAsset("Die Casting"));
        assertEquals("Tool / Mold / Die", ProjectService.inferToolingAsset("Extrusions"));
        assertEquals("Tool / Mold / Die", ProjectService.inferToolingAsset(null));
    }

    @Test
    void createProjectSetsCustomerOriginAndEngineeringFlag() {
        ProjectService service = new ProjectService(
                projectRepository, accountRepository, contactRepository, sequenceGenerator, auditService
        );
        UUID accountId = UUID.randomUUID();
        var user = new AuthenticatedUser(UUID.randomUUID(), accountId, UUID.randomUUID(), "c@acme.com", Role.CUSTOMER_EDITOR);

        when(sequenceGenerator.nextProjectCode()).thenReturn("PF-107198");
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        // SecurityContextHolder must have user for SecurityUtils.requireAccountAccess
        var auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(user, null);
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
        try {
            var summary = service.createProject(user, new ProjectDtos.CreateProjectRequest(
                    null, "Die Casting", "ENGINEERING", "COMPLEX", "Medical housing"
            ));
            assertEquals("CUSTOMER_DRIVEN", summary.rfqOrigin());
            assertEquals("Die", summary.inferredToolingAsset());
            assertEquals("GUIDED", summary.quotePath());
            assertTrue(summary.engineeringHelpRequested());
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }
}
