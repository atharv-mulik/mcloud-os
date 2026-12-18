package com.mcloud.eligibility;

import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/eligibility")
public class EligibilityController {

    private final EligibilityService eligibilityService;

    public EligibilityController(EligibilityService eligibilityService) {
        this.eligibilityService = eligibilityService;
    }

    @PostMapping("/evaluate")
    public EligibilityDtos.EvaluateResponse evaluate(@PathVariable UUID projectId,
                                                     @RequestBody EligibilityDtos.EvaluateRequest req) {
        return eligibilityService.evaluate(projectId, req);
    }
}
