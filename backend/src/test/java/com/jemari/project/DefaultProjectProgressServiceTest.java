package com.jemari.project;

import com.jemari.application.Application;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileRepository;
import com.jemari.project.dto.CreateProgressNoteRequest;
import com.jemari.project.dto.ProgressNoteResponse;
import com.jemari.project.dto.ProjectSummaryResponse;
import com.jemari.project.dto.UpdateProgressNoteRequest;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.umkm.UmkmProfile;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DefaultProjectProgressServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectProgressNoteRepository progressNoteRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FreelancerProfileRepository freelancerProfileRepository;

    @InjectMocks
    private DefaultProjectProgressService progressService;

    private User freelancerUser;
    private User otherFreelancerUser;
    private User umkmUser;
    private User otherUmkmUser;
    private FreelancerProfile freelancerProfile;
    private UmkmProfile umkmProfile;
    private ServicePackage servicePackage;
    private Project activeProject;
    private ProjectProgressNote sampleNote;

    @BeforeEach
    void setUp() {
        freelancerUser = new User();
        freelancerUser.setId(10L);
        freelancerUser.setEmail("freelancer@jemari.com");
        freelancerUser.setRole(Role.FREELANCER);

        otherFreelancerUser = new User();
        otherFreelancerUser.setId(11L);
        otherFreelancerUser.setEmail("other-freelancer@jemari.com");
        otherFreelancerUser.setRole(Role.FREELANCER);

        umkmUser = new User();
        umkmUser.setId(20L);
        umkmUser.setEmail("umkm@jemari.com");
        umkmUser.setRole(Role.UMKM);

        otherUmkmUser = new User();
        otherUmkmUser.setId(21L);
        otherUmkmUser.setEmail("other-umkm@jemari.com");
        otherUmkmUser.setRole(Role.UMKM);

        freelancerProfile = new FreelancerProfile(freelancerUser, "Budi Santoso");
        freelancerProfile.setId(5L);

        umkmProfile = new UmkmProfile();
        ReflectionTestUtils.setField(umkmProfile, "id", 30L);
        umkmProfile.setUser(umkmUser);
        umkmProfile.setBusinessName("Kopi Nusantara");
        umkmProfile.setCategory("Kuliner");

        servicePackage = new ServicePackage(
                10L,
                "Desain Logo & Kemasan",
                "Desain Grafis",
                "Paket lengkap branding UMKM",
                new BigDecimal("500000.00")
        );
        servicePackage.setId(40L);

        activeProject = new Project(umkmProfile, servicePackage, new BigDecimal("500000.00"), "Mohon bernuansa hangat");
        ReflectionTestUtils.setField(activeProject, "id", 100L);
        activeProject.setStatus(ProjectStatus.BERJALAN);

        sampleNote = new ProjectProgressNote(
                activeProject,
                freelancerUser,
                "Sketsa Awal Logo",
                "Sudah membuat 3 konsep sketsa awal untuk direview.",
                35,
                "https://drive.google.com/file/d/sketsa"
        );
        sampleNote.setId(200L);
        sampleNote.setCreatedAt(LocalDateTime.now().minusHours(2));
        sampleNote.setUpdatedAt(LocalDateTime.now().minusHours(2));
    }

    @Test
    @DisplayName("getFreelancerProjects mengembalikan daftar proyek dan ringkasan progres")
    void getFreelancerProjects_success() {
        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findAssignedToFreelancerUserId(10L)).thenReturn(List.of(activeProject));
        when(progressNoteRepository.countByProjectId(100L)).thenReturn(1L);
        when(progressNoteRepository.findFirstByProjectIdOrderByCreatedAtDescIdDesc(100L))
                .thenReturn(Optional.of(sampleNote));
        when(freelancerProfileRepository.findByUserId(10L)).thenReturn(Optional.of(freelancerProfile));

        List<ProjectSummaryResponse> result = progressService.getFreelancerProjects("freelancer@jemari.com");

        assertEquals(1, result.size());
        ProjectSummaryResponse summary = result.get(0);
        assertEquals(100L, summary.getId());
        assertEquals("Desain Logo & Kemasan", summary.getServicePackageTitle());
        assertEquals("Kopi Nusantara", summary.getUmkmBusinessName());
        assertEquals("Budi Santoso", summary.getFreelancerName());
        assertEquals(1L, summary.getProgressCount());
        assertEquals(35, summary.getLatestProgressPercentage());
        assertEquals("Sketsa Awal Logo", summary.getLatestProgressTitle());
    }

    @Test
    @DisplayName("getFreelancerProjectById mendukung proyek yang berasal dari Application")
    void getFreelancerProjectById_viaApplicationOwnership_success() {
        ServicePackage otherPackage = new ServicePackage(999L, "Jasa Foto", "Fotografi", "Desc", new BigDecimal("300000"));
        otherPackage.setId(41L);

        Application application = new Application();
        ReflectionTestUtils.setField(application, "id", 55L);
        application.setFreelancerProfile(freelancerProfile);

        Project appProject = new Project(umkmProfile, otherPackage, new BigDecimal("300000"), "Catatan");
        ReflectionTestUtils.setField(appProject, "id", 101L);
        appProject.setApplication(application);
        appProject.setStatus(ProjectStatus.BERJALAN);

        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findByIdWithParticipants(101L)).thenReturn(Optional.of(appProject));
        when(progressNoteRepository.countByProjectId(101L)).thenReturn(0L);
        when(progressNoteRepository.findFirstByProjectIdOrderByCreatedAtDescIdDesc(101L))
                .thenReturn(Optional.empty());

        ProjectSummaryResponse result = progressService.getFreelancerProjectById("freelancer@jemari.com", 101L);

        assertEquals(101L, result.getId());
        assertEquals("Budi Santoso", result.getFreelancerName());
        assertEquals(0, result.getLatestProgressPercentage());
    }

    @Test
    @DisplayName("getProgressNotes dapat diakses oleh Freelancer dan UMKM pemilik proyek")
    void getProgressNotes_accessibleByFreelancerAndUmkmOwner() {
        when(userRepository.findByEmail("umkm@jemari.com")).thenReturn(Optional.of(umkmUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));
        when(progressNoteRepository.findByProjectIdOrderByCreatedAtDescIdDesc(100L))
                .thenReturn(List.of(sampleNote));
        when(freelancerProfileRepository.findByUserId(10L)).thenReturn(Optional.of(freelancerProfile));

        List<ProgressNoteResponse> notes = progressService.getProgressNotes("umkm@jemari.com", 100L);

        assertEquals(1, notes.size());
        assertEquals("Sketsa Awal Logo", notes.get(0).getTitle());
        assertEquals("Budi Santoso", notes.get(0).getFreelancerName());
        assertEquals(35, notes.get(0).getProgressPercentage());
    }

    @Test
    @DisplayName("getProgressNotes menolak UMKM yang bukan pemilik proyek dengan 403")
    void getProgressNotes_otherUmkm_throwsForbidden() {
        when(userRepository.findByEmail("other-umkm@jemari.com")).thenReturn(Optional.of(otherUmkmUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));

        AppException ex = assertThrows(AppException.class,
                () -> progressService.getProgressNotes("other-umkm@jemari.com", 100L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    @DisplayName("createProgressNote berhasil menyimpan catatan progres baru")
    void createProgressNote_success() {
        CreateProgressNoteRequest request = new CreateProgressNoteRequest(
                "  Revisi Warna Utama  ",
                "  Warna logo disesuaikan dengan palet hijau dan emas.  ",
                70,
                "https://example.com/preview.png"
        );

        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));
        when(progressNoteRepository.save(any(ProjectProgressNote.class))).thenAnswer(inv -> {
            ProjectProgressNote saved = inv.getArgument(0);
            saved.setId(201L);
            saved.setCreatedAt(LocalDateTime.now());
            saved.setUpdatedAt(LocalDateTime.now());
            return saved;
        });
        when(freelancerProfileRepository.findByUserId(10L)).thenReturn(Optional.of(freelancerProfile));

        ProgressNoteResponse response = progressService.createProgressNote("freelancer@jemari.com", 100L, request);

        assertNotNull(response);
        assertEquals(201L, response.getId());
        assertEquals("Revisi Warna Utama", response.getTitle());
        assertEquals("Warna logo disesuaikan dengan palet hijau dan emas.", response.getDescription());
        assertEquals(70, response.getProgressPercentage());
        assertEquals("https://example.com/preview.png", response.getAttachmentUrl());
        verify(progressNoteRepository).save(any(ProjectProgressNote.class));
    }

    @Test
    @DisplayName("createProgressNote menolak proyek berstatus DIBATALKAN")
    void createProgressNote_cancelledProject_throwsBadRequest() {
        activeProject.setStatus(ProjectStatus.DIBATALKAN);
        CreateProgressNoteRequest request = new CreateProgressNoteRequest("Update", "Detail", 50, null);

        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));

        AppException ex = assertThrows(AppException.class,
                () -> progressService.createProgressNote("freelancer@jemari.com", 100L, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(progressNoteRepository, never()).save(any());
    }

    @Test
    @DisplayName("proyek SELESAI menolak mutasi catatan progres")
    void completedProject_rejectsProgressNoteMutations() {
        activeProject.setStatus(ProjectStatus.SELESAI);
        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));

        AppException createException = assertThrows(AppException.class, () ->
                progressService.createProgressNote(
                        "freelancer@jemari.com",
                        100L,
                        new CreateProgressNoteRequest("Update", "Detail", 50, null)
                ));
        AppException updateException = assertThrows(AppException.class, () ->
                progressService.updateProgressNote(
                        "freelancer@jemari.com",
                        100L,
                        200L,
                        new UpdateProgressNoteRequest("Update", "Detail", 50, null)
                ));
        AppException deleteException = assertThrows(AppException.class, () ->
                progressService.deleteProgressNote("freelancer@jemari.com", 100L, 200L));

        assertEquals(HttpStatus.BAD_REQUEST, createException.getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, updateException.getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, deleteException.getStatus());
        verifyNoInteractions(progressNoteRepository);
    }

    @Test
    @DisplayName("createProgressNote menolak tautan lampiran tidak valid (skema berbahaya)")
    void createProgressNote_invalidAttachmentUrl_throwsBadRequest() {
        CreateProgressNoteRequest request = new CreateProgressNoteRequest(
                "Finalisasi",
                "Catatan final",
                100,
                "javascript:alert(1)"
        );

        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));

        AppException ex = assertThrows(AppException.class,
                () -> progressService.createProgressNote("freelancer@jemari.com", 100L, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(progressNoteRepository, never()).save(any());
    }

    @Test
    @DisplayName("createProgressNote menolak freelancer lain dengan 403 Forbidden")
    void createProgressNote_otherFreelancer_throwsForbidden() {
        CreateProgressNoteRequest request = new CreateProgressNoteRequest("Update", "Detail", 20, null);

        when(userRepository.findByEmail("other-freelancer@jemari.com")).thenReturn(Optional.of(otherFreelancerUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));

        AppException ex = assertThrows(AppException.class,
                () -> progressService.createProgressNote("other-freelancer@jemari.com", 100L, request));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(progressNoteRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateProgressNote berhasil mengubah catatan progres milik proyek")
    void updateProgressNote_success() {
        UpdateProgressNoteRequest request = new UpdateProgressNoteRequest(
                "Finalisasi File Master",
                "Seluruh file AI, PNG, dan PDF siap diunduh.",
                100,
                "https://drive.google.com/file/d/final"
        );

        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));
        when(progressNoteRepository.findByIdAndProjectId(200L, 100L)).thenReturn(Optional.of(sampleNote));
        when(progressNoteRepository.save(any(ProjectProgressNote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(freelancerProfileRepository.findByUserId(10L)).thenReturn(Optional.of(freelancerProfile));

        ProgressNoteResponse updated = progressService.updateProgressNote(
                "freelancer@jemari.com", 100L, 200L, request
        );

        assertEquals("Finalisasi File Master", updated.getTitle());
        assertEquals(100, updated.getProgressPercentage());
        assertEquals("https://drive.google.com/file/d/final", updated.getAttachmentUrl());
        verify(progressNoteRepository).save(sampleNote);
    }

    @Test
    @DisplayName("updateProgressNote melempar ResourceNotFoundException jika catatan tidak ditemukan")
    void updateProgressNote_notFound_throwsResourceNotFound() {
        UpdateProgressNoteRequest request = new UpdateProgressNoteRequest("Judul", "Deskripsi", 50, null);

        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));
        when(progressNoteRepository.findByIdAndProjectId(999L, 100L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> progressService.updateProgressNote("freelancer@jemari.com", 100L, 999L, request));
    }

    @Test
    @DisplayName("deleteProgressNote berhasil menghapus catatan progres")
    void deleteProgressNote_success() {
        when(userRepository.findByEmail("freelancer@jemari.com")).thenReturn(Optional.of(freelancerUser));
        when(projectRepository.findByIdWithParticipants(100L)).thenReturn(Optional.of(activeProject));
        when(progressNoteRepository.findByIdAndProjectId(200L, 100L)).thenReturn(Optional.of(sampleNote));

        progressService.deleteProgressNote("freelancer@jemari.com", 100L, 200L);

        verify(progressNoteRepository).delete(sampleNote);
    }

    @Test
    @DisplayName("deleteProgressNote menolak akun UMKM dengan 403 Forbidden")
    void deleteProgressNote_asUmkm_throwsForbidden() {
        when(userRepository.findByEmail("umkm@jemari.com")).thenReturn(Optional.of(umkmUser));

        AppException ex = assertThrows(AppException.class,
                () -> progressService.deleteProgressNote("umkm@jemari.com", 100L, 200L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(progressNoteRepository, never()).delete(any());
    }
}
