package com.jemari.review.gateway;

import com.jemari.application.Application;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileService;
import com.jemari.project.Project;
import com.jemari.project.ProjectService;
import com.jemari.project.ProjectStatus;
import com.jemari.review.gateway.FreelancerProfileGateway.FreelancerProfileSnapshot;
import com.jemari.review.gateway.ProjectGateway.ProjectSnapshot;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.umkm.UmkmProfile;
import com.jemari.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultReviewGatewaysTest {

    @Mock
    private ProjectService projectService;

    @Mock
    private FreelancerProfileService freelancerProfileService;

    @Test
    @DisplayName("DefaultProjectGateway memetakan pemilik UMKM, freelancerId paket, dan status SELESAI")
    void defaultProjectGateway_MapsServicePackageProject() {
        DefaultProjectGateway gateway = new DefaultProjectGateway(projectService);

        User umkmUser = new User();
        umkmUser.setId(10L);
        UmkmProfile umkmProfile = new UmkmProfile();
        umkmProfile.setUser(umkmUser);

        ServicePackage servicePackage = new ServicePackage(20L, "Desain Kemasan", "Desain", "Desc", BigDecimal.TEN);

        Project project = new Project(umkmProfile, servicePackage, BigDecimal.TEN, "Catatan");
        project.setStatus(ProjectStatus.SELESAI);

        when(projectService.getById(100L)).thenReturn(project);
        when(projectService.isStatus(100L, ProjectStatus.SELESAI)).thenReturn(true);

        Optional<ProjectSnapshot> snapshot = gateway.getProject(100L);

        assertTrue(snapshot.isPresent());
        assertEquals(10L, snapshot.get().umkmUserId());
        assertEquals(20L, snapshot.get().freelancerUserId());
        assertTrue(snapshot.get().completed());
    }

    @Test
    @DisplayName("DefaultProjectGateway memprioritaskan freelancer dari Application jika tersedia")
    void defaultProjectGateway_PrefersApplicationFreelancer() {
        DefaultProjectGateway gateway = new DefaultProjectGateway(projectService);

        User umkmUser = new User();
        umkmUser.setId(10L);
        UmkmProfile umkmProfile = new UmkmProfile();
        umkmProfile.setUser(umkmUser);

        User applicantUser = new User();
        applicantUser.setId(30L);
        FreelancerProfile freelancerProfile = new FreelancerProfile(applicantUser, "Siti");
        Application application = new Application();
        application.setFreelancerProfile(freelancerProfile);

        ServicePackage servicePackage = new ServicePackage(20L, "Desain", "Desain", "Desc", BigDecimal.TEN);

        Project project = new Project(umkmProfile, servicePackage, BigDecimal.TEN, "Catatan");
        project.setApplication(application);
        project.setStatus(ProjectStatus.BERJALAN);

        when(projectService.getById(101L)).thenReturn(project);
        when(projectService.isStatus(101L, ProjectStatus.SELESAI)).thenReturn(false);

        Optional<ProjectSnapshot> snapshot = gateway.getProject(101L);

        assertTrue(snapshot.isPresent());
        assertEquals(30L, snapshot.get().freelancerUserId());
        assertFalse(snapshot.get().completed());
    }

    @Test
    @DisplayName("DefaultProjectGateway mengembalikan empty jika proyek tidak ditemukan")
    void defaultProjectGateway_ReturnsEmptyWhenNotFound() {
        DefaultProjectGateway gateway = new DefaultProjectGateway(projectService);
        when(projectService.getById(999L)).thenThrow(new ResourceNotFoundException("Proyek tidak ditemukan"));

        Optional<ProjectSnapshot> snapshot = gateway.getProject(999L);

        assertTrue(snapshot.isEmpty());
    }

    @Test
    @DisplayName("DefaultFreelancerProfileGateway memetakan FreelancerProfile ke snapshot")
    void defaultFreelancerProfileGateway_MapsProfile() {
        DefaultFreelancerProfileGateway gateway = new DefaultFreelancerProfileGateway(freelancerProfileService);

        User user = new User();
        user.setId(20L);
        FreelancerProfile profile = new FreelancerProfile(user, "Budi Santoso");
        profile.setId(200L);

        when(freelancerProfileService.findProfileEntityByUserId(20L)).thenReturn(Optional.of(profile));

        Optional<FreelancerProfileSnapshot> result = gateway.findByUserId(20L);

        assertTrue(result.isPresent());
        assertEquals(200L, result.get().freelancerProfileId());
        assertEquals(20L, result.get().freelancerUserId());
        assertEquals("Budi Santoso", result.get().fullName());
    }
}
