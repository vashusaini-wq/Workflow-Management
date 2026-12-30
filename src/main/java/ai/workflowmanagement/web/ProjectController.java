package ai.workflowmanagement.web;

import ai.workflowmanagement.dto.ProjectDtos;
import ai.workflowmanagement.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectDtos.Response> list() {
        return projectService.list().stream().map(ProjectDtos.Response::from).toList();
    }

    @GetMapping("/{id}")
    public ProjectDtos.Response get(@PathVariable UUID id) {
        return ProjectDtos.Response.from(projectService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectDtos.Response create(@Valid @RequestBody ProjectDtos.CreateRequest request) {
        return ProjectDtos.Response.from(
                projectService.create(request.name(), request.description(), request.repoUrl()));
    }
}
