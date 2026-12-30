package com.jemari.project;

import com.jemari.application.Application;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.umkm.UmkmProfile;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DefaultProjectService implements ProjectService {

    private final ProjectRepository projectRepository;

    public DefaultProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    public Project createProjectFromCatalog(UmkmProfile umkmProfile, ServicePackage servicePackage, String notes) {
        Project project = new Project(umkmProfile, servicePackage, servicePackage.getBasePrice(), notes);
        return projectRepository.save(project);
    }

    @Override
    public Project createFromApplication(Application application) {
        // BELUM DIIMPLEMENTASI: butuh cara mengambil UmkmProfile dan ServicePackage
        // dari sebuah Application (lewat ServiceRequest milik Clavin, PBI-05/17).
        // Signature method ini sudah final untuk dipanggil Ignatius (PBI-23),
        // tapi badan method perlu didiskusikan bareng Ignatius/Clavin dulu
        // sebelum diimplementasi sungguhan.
        throw new UnsupportedOperationException(
                "createFromApplication belum diimplementasi - perlu desain bareng Ignatius/Clavin untuk PBI-23");
    }

    @Override
    public Project getById(Long projectId) {
        return projectRepository.findByIdWithParticipants(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyek tidak ditemukan"));
    }

    @Override
    public List<Project> getByUmkmProfileId(Long umkmProfileId) {
        return projectRepository.findByUmkmProfileIdWithDetails(umkmProfileId);
    }

    @Override
    public List<Project> getByFreelancerId(Long freelancerId) {
        return projectRepository.findByServicePackageFreelancerId(freelancerId);
    }

    @Override
    public Project updateNotes(Long projectId, String notes) {
        Project project = getById(projectId);
        project.setNotes(notes);
        return projectRepository.save(project);
    }

    @Override
    public Project cancel(Long projectId) {
        Project project = getById(projectId);
        project.setStatus(ProjectStatus.DIBATALKAN);
        return projectRepository.save(project);
    }

    @Override
    public boolean isStatus(Long projectId, ProjectStatus status) {
        return getById(projectId).getStatus() == status;
    }

    @Override
    public Project updateStatus(Long projectId, ProjectStatus newStatus) {
        Project project = getById(projectId);
        project.setStatus(newStatus);
        return projectRepository.save(project);
    }
}
