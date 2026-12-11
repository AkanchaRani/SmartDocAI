package com.akancha.smartdocai.service.impl;

import com.akancha.smartdocai.dto.ProjectRequest;
import com.akancha.smartdocai.dto.ProjectResponse;
import com.akancha.smartdocai.entity.Project;
import com.akancha.smartdocai.repository.ProjectRepository;
import com.akancha.smartdocai.service.ProjectService;
import com.akancha.smartdocai.service.WorkspaceAccess;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class ProjectServiceImpl implements ProjectService {

    private final WorkspaceAccess access;
    private final ProjectRepository projectRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository, WorkspaceAccess access) {
        this.access = access;
        this.projectRepository = projectRepository;
    }

    // Save Project
    @Override
    public ProjectResponse saveProject(ProjectRequest request) {
        if (request.getUserId() != null) {
            access.requireUser(request.getUserId());
        }

        Project project = new Project();

        project.setProjectName(request.getProjectName());
        project.setDescription(request.getDescription());
        project.setTechnology(request.getTechnology());
        project.setVersion(request.getVersion());
        project.setStatus(request.getStatus());
        project.setUserId(access.userId());
        project.setCreatedDate(LocalDate.now());

        Project savedProject = projectRepository.save(project);

        return mapToResponse(savedProject);
    }

    // Get  Projects
    @Override
    public List<ProjectResponse> getProjectsByUserId(Long userId) {

        access.requireUser(userId);
        List<Project> projects = projectRepository.findByUserId(userId);

        return projects.stream()
                .map(this::mapToResponse)
                .toList();
    }
    // Get Project By Id
    @Override
    public ProjectResponse getProjectById(Long id) {

        Project project = access.requireProject(id);

        return mapToResponse(project);
    }

    // Update Project
    @Override
    public ProjectResponse updateProject(Long id, ProjectRequest request) {
        if (request.getUserId() != null) {
            access.requireUser(request.getUserId());
        }

        Project project = access.requireProject(id);

        project.setProjectName(request.getProjectName());
        project.setDescription(request.getDescription());
        project.setTechnology(request.getTechnology());
        project.setVersion(request.getVersion());
        project.setStatus(request.getStatus());

        Project updatedProject = projectRepository.save(project);

        return mapToResponse(updatedProject);
    }

    // Delete Project
    @Override
    public void deleteProject(Long id) {

        Project project = access.requireProject(id);

        projectRepository.delete(project);
    }

    // Helper method to convert Entity to Response DTO
    private ProjectResponse mapToResponse(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getProjectName(),
                project.getDescription(),
                project.getTechnology(),
                project.getVersion(),
                project.getStatus(),
                project.getCreatedDate(),
                project.getUserId()
        );
    }
}
