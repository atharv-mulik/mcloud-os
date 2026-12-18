package com.mcloud.rfq;

import com.mcloud.auth.SecurityUtils;
import com.mcloud.project.ProjectService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class RfqController {

    private final RfqService rfqService;
    private final RfqRepository rfqRepository;
    private final ProjectService projectService;

    public RfqController(RfqService rfqService, RfqRepository rfqRepository, ProjectService projectService) {
        this.rfqService = rfqService;
        this.rfqRepository = rfqRepository;
        this.projectService = projectService;
    }

    @GetMapping("/projects/{projectId}/rfq/summary")
    public RfqDtos.RfqSummaryResponse getSummary(@PathVariable UUID projectId) {
        var project = projectService.getAuthorizedProject(projectId);
        var rfq = rfqRepository.findByProjectId(projectId).orElse(null);
        return rfqService.toSummary(rfq, project);
    }

    @PostMapping("/projects/{projectId}/rfq/submit")
    public RfqDtos.RfqSummaryResponse submitRfq(@PathVariable UUID projectId) {
        return rfqService.submitRfq(projectId, SecurityUtils.currentUser());
    }

    @PostMapping("/projects/{projectId}/instant-quote/request-review")
    public RfqDtos.RfqSummaryResponse requestEngineeringReview(@PathVariable UUID projectId) {
        return rfqService.requestFinalEngineeringReview(projectId, SecurityUtils.currentUser());
    }

    @GetMapping("/rfqs/mine")
    public List<RfqDtos.CustomerProjectRow> myRfqs() {
        return rfqService.listCustomerRfqs(SecurityUtils.currentUser());
    }
}
