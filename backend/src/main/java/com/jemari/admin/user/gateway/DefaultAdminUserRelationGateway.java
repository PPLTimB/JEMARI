package com.jemari.admin.user.gateway;

import com.jemari.project.Project;
import com.jemari.project.ProjectService;
import com.jemari.project.ProjectStatus;
import com.jemari.revision.repository.RevisionRequestRepository;
import com.jemari.umkm.UmkmProfileRepository;
import com.jemari.user.Role;
import com.jemari.user.User;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Adapter default {@link AdminUserRelationGateway} yang memanggil {@link ProjectService},
 * {@link UmkmProfileRepository}, dan {@link RevisionRequestRepository} apa adanya.
 */
@Component
public class DefaultAdminUserRelationGateway implements AdminUserRelationGateway {

    private final ProjectService projectService;
    private final UmkmProfileRepository umkmProfileRepository;
    private final RevisionRequestRepository revisionRequestRepository;

    public DefaultAdminUserRelationGateway(
            ProjectService projectService,
            UmkmProfileRepository umkmProfileRepository,
            RevisionRequestRepository revisionRequestRepository
    ) {
        this.projectService = projectService;
        this.umkmProfileRepository = umkmProfileRepository;
        this.revisionRequestRepository = revisionRequestRepository;
    }

    @Override
    public ProjectCounts countProjects(User user) {
        List<Project> projects;
        if (user.getRole() == Role.UMKM) {
            projects = umkmProfileRepository.findByUserId(user.getId())
                    .map(profile -> projectService.getByUmkmProfileId(profile.getId()))
                    .orElseGet(Collections::emptyList);
        } else if (user.getRole() == Role.FREELANCER) {
            projects = projectService.getByFreelancerId(user.getId());
        } else {
            return new ProjectCounts(0L, 0L);
        }

        long total = projects.size();
        // Asumsi sementara: proyek berjalan = status selain SELESAI dan DIBATALKAN.
        long active = projects.stream()
                .filter(project -> project.getStatus() != ProjectStatus.SELESAI
                        && project.getStatus() != ProjectStatus.DIBATALKAN)
                .count();
        return new ProjectCounts(total, active);
    }

    @Override
    public boolean hasRevisionRequests(Long userId) {
        // RevisionRequestRepository belum menyediakan method existsByRequesterUserId.
        return revisionRequestRepository.findAll().stream()
                .anyMatch(revision -> userId.equals(revision.getRequesterUserId()));
    }
}
