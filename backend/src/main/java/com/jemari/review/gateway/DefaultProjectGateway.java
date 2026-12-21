package com.jemari.review.gateway;

import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.project.Project;
import com.jemari.project.ProjectService;
import com.jemari.project.ProjectStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Adapter {@link ProjectGateway} yang memanggil {@link ProjectService} milik modul proyek.
 */
@Component("pbi16ProjectGateway")
public class DefaultProjectGateway implements ProjectGateway {

    private final ProjectService projectService;

    public DefaultProjectGateway(ProjectService projectService) {
        this.projectService = projectService;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectSnapshot> getProject(Long projectId) {
        try {
            Project project = projectService.getById(projectId);
            Long umkmUserId = extractUmkmUserId(project);
            Long freelancerUserId = extractFreelancerUserId(project);
            boolean completed = projectService.isStatus(projectId, ProjectStatus.SELESAI);
            return Optional.of(new ProjectSnapshot(project.getId(), umkmUserId, freelancerUserId, completed));
        } catch (ResourceNotFoundException ex) {
            return Optional.empty();
        }
    }

    private Long extractUmkmUserId(Project project) {
        if (project.getUmkmProfile() == null || project.getUmkmProfile().getUser() == null) {
            return null;
        }
        return project.getUmkmProfile().getUser().getId();
    }

    private Long extractFreelancerUserId(Project project) {
        if (project.getApplication() != null
                && project.getApplication().getFreelancerProfile() != null
                && project.getApplication().getFreelancerProfile().getUser() != null) {
            return project.getApplication().getFreelancerProfile().getUser().getId();
        }
        if (project.getServicePackage() != null) {
            return project.getServicePackage().getFreelancerId();
        }
        return null;
    }
}
