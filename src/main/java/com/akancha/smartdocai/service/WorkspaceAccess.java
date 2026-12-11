package com.akancha.smartdocai.service;

import com.akancha.smartdocai.entity.Project;
import com.akancha.smartdocai.exception.ResourceNotFoundException;
import com.akancha.smartdocai.repository.ProjectRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class WorkspaceAccess {

    private final ProjectRepository projects;

    public WorkspaceAccess(ProjectRepository projects) {
        this.projects = projects;
    }

    public Long userId() {
        return (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    public void requireUser(Long id) {
        if (!userId().equals(id)) {
            throw new ResourceNotFoundException("User not found");
        }
    }

    public Project requireProject(Long id) {
        return projects.findByIdAndUserId(id, userId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }
}
