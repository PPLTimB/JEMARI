package com.jemari.project;

import com.jemari.application.Application;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.umkm.UmkmProfile;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

public interface ProjectService {

    Project createProjectFromCatalog(UmkmProfile umkmProfile, ServicePackage servicePackage, String notes);

    Project createFromApplication(Application application);

    Project getById(Long projectId);

    List<Project> getByUmkmProfileId(Long umkmProfileId);

    List<Project> getByFreelancerId(Long freelancerId);

    Project updateNotes(Long projectId, String notes);

    Project cancel(Long projectId);

    boolean isStatus(Long projectId, ProjectStatus status);

    Project updateStatus(Long projectId, ProjectStatus newStatus);
}
