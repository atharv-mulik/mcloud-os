package com.mcloud.eligibility;

import com.mcloud.project.Project;
import com.mcloud.project.ProjectService;
import com.mcloud.requirements.DesignRequirement;
import com.mcloud.requirements.DesignRequirementRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class EligibilityService {

    private static final Set<String> APPROVED_INSTANT_MATERIALS = Set.of(
            "ABS", "PC/ABS", "PC", "PP", "Nylon", "Nylon+GF", "POM", "HDPE", "PBT"
    );
    private static final Set<String> APPROVED_INSTANT_COLOURS = Set.of("Black", "White", "Natural");

    private final ProjectService projectService;
    private final DesignRequirementRepository requirementRepository;

    public EligibilityService(ProjectService projectService, DesignRequirementRepository requirementRepository) {
        this.projectService = projectService;
        this.requirementRepository = requirementRepository;
    }

    public EligibilityDtos.EvaluateResponse evaluate(UUID projectId, EligibilityDtos.EvaluateRequest req) {
        Project project = projectService.getAuthorizedProject(projectId);
        List<DesignRequirement> designs = requirementRepository.findByProjectIdOrderByUpdatedAtAsc(projectId);
        DesignRequirement primary = designs.isEmpty() ? new DesignRequirement() : designs.get(0);

        int score = 0;

        if ("GUIDED".equalsIgnoreCase(project.getQuotePath())) score += 2;
        if ("MEDIUM".equalsIgnoreCase(project.getComplexity())) score += 2;
        else if ("COMPLEX".equalsIgnoreCase(project.getComplexity())) score += 4;
        if (project.isEngineeringHelpRequested()) score += 3;

        if (!req.partWithin4x6x2()) score += 5;
        if (req.complexSideActions() || req.sideActionsCount() >= 3) score += 5;
        else if (req.sideActionsCount() == 2) score += 1;

        boolean toolLifeOk = "< 10k Parts".equalsIgnoreCase(primary.getToolLife());
        if (!toolLifeOk) score += 4;

        boolean leadTimeOk = "3-4 weeks for T1".equalsIgnoreCase(primary.getLeadTime());
        if (!leadTimeOk) score += 3;

        boolean materialOk = primary.getMaterial() != null && APPROVED_INSTANT_MATERIALS.contains(primary.getMaterial());
        if (!materialOk) score += 5;

        boolean colourOk = primary.getColour() != null && APPROVED_INSTANT_COLOURS.contains(primary.getColour());
        if (!colourOk) score += 4;

        if (req.insertsOrThreads()) score += 6;
        if ("COMPLEX".equalsIgnoreCase(project.getComplexity())) score += 2;
        if ("Need engineering guidance".equalsIgnoreCase(req.goal())) score += 3;
        if ("Best cosmetic quality".equalsIgnoreCase(req.priority())) score += 1;
        if (req.highCosmetic()) score += 2;
        if (primary.getFinish() != null && primary.getFinish().toUpperCase().startsWith("SPI-A")) score += 2;
        if (primary.getTolerance() != null
                && !"Standard".equalsIgnoreCase(primary.getTolerance())
                && !"Need help determining".equalsIgnoreCase(primary.getTolerance())) {
            score += 2;
        }
        if ("Medical / regulated".equalsIgnoreCase(req.environment())) score += 3;
        if (req.compliance() != null && !req.compliance().isBlank()
                && !"None".equalsIgnoreCase(req.compliance())
                && !"Standard inspection".equalsIgnoreCase(req.compliance())) {
            score += 3;
        }
        if ("Insert mold".equalsIgnoreCase(req.moldType()) || "Overmold (2K/3K)".equalsIgnoreCase(req.moldType())) {
            score += 3;
        }
        if (req.hotRunner()) score += 2;

        String status;
        String route;
        String confidence;
        if (score <= 2) {
            status = "Eligible for Instant Quote";
            route = "INSTANT_QUOTE";
            confidence = "High";
        } else if (score <= 7) {
            status = "Review Needed";
            route = "DFM_LITE";
            confidence = "Medium";
        } else {
            status = "Guided RFQ Required";
            route = "GUIDED_RFQ";
            confidence = "Reviewed";
        }

        List<EligibilityDtos.EligibilityCheckItem> checks = new ArrayList<>();
        checks.add(check("Instant path with no engineering help", "INSTANT".equalsIgnoreCase(project.getQuotePath()) && !project.isEngineeringHelpRequested()));
        checks.add(check("Part within 4 x 6 x 2 in", req.partWithin4x6x2()));
        checks.add(check("At most 2 simple side actions", !req.complexSideActions() && req.sideActionsCount() <= 2));
        checks.add(check("Tool life < 10k parts", toolLifeOk));
        checks.add(check("T1 lead time 3-4 weeks", leadTimeOk));
        checks.add(check("Approved material", materialOk));
        checks.add(check("Colour Black, White, or Natural", colourOk));
        checks.add(check("No inserts or threads", !req.insertsOrThreads()));

        EligibilityDtos.InstantEstimate estimate = computeInstantEstimate(req, primary);

        return new EligibilityDtos.EvaluateResponse(
                score, status, route, confidence, checks, estimate, project.getPurchasableStatus()
        );
    }

    /**
     * Rule 6.2: Budgetary instant tooling estimate.
     */
    public EligibilityDtos.InstantEstimate computeInstantEstimate(EligibilityDtos.EvaluateRequest req, DesignRequirement primary) {
        int base = switch (req.sourcingPreference() != null ? req.sourcingPreference() : "No preference") {
            case "Domestic" -> 6800;
            case "Offshore" -> 5400;
            default -> 5900;
        };
        int adders = 0;
        if (primary.getFinish() != null && primary.getFinish().toUpperCase().startsWith("SPI-A")) {
            adders += 700;
        }
        if (primary.getTolerance() != null && !"Standard".equalsIgnoreCase(primary.getTolerance())) {
            adders += 450;
        }
        if (Boolean.TRUE.equals(primary.getFamilyMoldAllowed())) {
            adders += 1800;
        } else {
            adders += 180 * Math.max(0, req.sideActionsCount());
        }
        int low = base + adders;
        int high = low + 700;
        return new EligibilityDtos.InstantEstimate(low, high);
    }

    private EligibilityDtos.EligibilityCheckItem check(String label, boolean met) {
        return new EligibilityDtos.EligibilityCheckItem(label, met, met ? "Met" : "Review");
    }
}
