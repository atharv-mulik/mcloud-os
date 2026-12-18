package com.mcloud.eligibility;

import com.mcloud.project.Project;
import com.mcloud.project.ProjectService;
import com.mcloud.requirements.DesignRequirement;
import com.mcloud.requirements.DesignRequirementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EligibilityServiceTest {

    @Mock private ProjectService projectService;
    @Mock private DesignRequirementRepository requirementRepository;
    private EligibilityService service;

    @BeforeEach
    void setUp() {
        service = new EligibilityService(projectService, requirementRepository);
    }

    @Test
    void simpleInstantPartScoresZeroAndIsEligible() {
        UUID projectId = UUID.randomUUID();
        Project p = new Project();
        p.setQuotePath("INSTANT");
        p.setComplexity("SIMPLE");
        p.setEngineeringHelpRequested(false);

        DesignRequirement dr = new DesignRequirement();
        dr.setMaterial("ABS");
        dr.setColour("Black");
        dr.setFinish("SPI-B2");
        dr.setTolerance("Standard");
        dr.setToolLife("< 10k Parts");
        dr.setLeadTime("3-4 weeks for T1");

        when(projectService.getAuthorizedProject(projectId)).thenReturn(p);
        when(requirementRepository.findByProjectIdOrderByUpdatedAtAsc(projectId)).thenReturn(List.of(dr));

        var res = service.evaluate(projectId, new EligibilityDtos.EvaluateRequest(
                "No preference", true, 0, false, false, "Quote", "Speed", false, "Standard", "None", "2-plate", false
        ));

        assertEquals(0, res.riskScore());
        assertEquals("Eligible for Instant Quote", res.status());
        assertEquals("INSTANT_QUOTE", res.route());
        assertEquals("High", res.confidence());
        assertEquals(5900, res.instantEstimate().lowUsd());
        assertEquals(6600, res.instantEstimate().highUsd());
    }

    @Test
    void spiAAndTightToleranceAndDomesticAddersApply() {
        UUID projectId = UUID.randomUUID();
        Project p = new Project();
        p.setQuotePath("INSTANT");
        p.setComplexity("SIMPLE");

        DesignRequirement dr = new DesignRequirement();
        dr.setMaterial("PC/ABS");
        dr.setColour("White");
        dr.setFinish("SPI-A2");
        dr.setTolerance("Tight");
        dr.setToolLife("< 10k Parts");
        dr.setLeadTime("3-4 weeks for T1");

        when(projectService.getAuthorizedProject(projectId)).thenReturn(p);
        when(requirementRepository.findByProjectIdOrderByUpdatedAtAsc(projectId)).thenReturn(List.of(dr));

        var res = service.evaluate(projectId, new EligibilityDtos.EvaluateRequest(
                "Domestic", true, 1, false, false, "Quote", "Speed", false, "Standard", "None", "2-plate", false
        ));

        // 6800 (Domestic) + 700 (SPI-A) + 450 (Tight) + 180 (1 slider) = 8130
        assertEquals(8130, res.instantEstimate().lowUsd());
        assertEquals(8830, res.instantEstimate().highUsd());
        assertEquals("Review Needed", res.status());
    }
}
