package com.mcloud.requirements;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/requirements")
public class RequirementsController {

    private final RequirementsService requirementsService;

    public RequirementsController(RequirementsService requirementsService) {
        this.requirementsService = requirementsService;
    }

    @GetMapping
    public List<DesignRequirement> list(@PathVariable UUID projectId) {
        return requirementsService.listForProject(projectId);
    }

    @PutMapping("/{designId}")
    public DesignRequirement updateDesign(@PathVariable UUID projectId,
                                          @PathVariable UUID designId,
                                          @RequestBody RequirementsDtos.UpdateDesignRequest req) {
        return requirementsService.updateDesign(projectId, designId, req);
    }

    @PostMapping("/apply-shared")
    public List<DesignRequirement> applyShared(@PathVariable UUID projectId,
                                               @RequestBody RequirementsDtos.SharedDefaultsRequest req) {
        return requirementsService.applySharedDefaults(projectId, req);
    }
}
