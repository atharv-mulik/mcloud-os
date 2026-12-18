package com.mcloud.project;

import com.mcloud.auth.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectDtos.ProjectSummary> listProjects() {
        return projectService.listProjects(SecurityUtils.currentUser());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectDtos.ProjectSummary createProject(@RequestBody ProjectDtos.CreateProjectRequest req) {
        return projectService.createProject(SecurityUtils.currentUser(), req);
    }

    @GetMapping("/{id}")
    public ProjectDtos.ProjectSummary getProject(@PathVariable UUID id) {
        return projectService.getProject(id);
    }

    @PatchMapping("/{id}/basics")
    public ProjectDtos.ProjectSummary updateBasics(@PathVariable UUID id,
                                                   @RequestBody ProjectDtos.UpdateBasicsRequest req) {
        return projectService.updateBasics(id, SecurityUtils.currentUser(), req);
    }
}
