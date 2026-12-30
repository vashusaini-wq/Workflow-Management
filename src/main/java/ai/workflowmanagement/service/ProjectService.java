package ai.workflowmanagement.service;

import ai.workflowmanagement.domain.Project;
import ai.workflowmanagement.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public List<Project> list() {
        return projectRepository.findAll();
    }

    public Project get(UUID id) {
        return projectRepository.findById(id).orElseThrow(() -> new NoSuchElementException("project not found: " + id));
    }

    public Project create(String name, String description, String repoUrl) {
        Project project = new Project();
        project.setName(name);
        project.setDescription(description);
        project.setRepoUrl(repoUrl);
        return projectRepository.save(project);
    }
}
