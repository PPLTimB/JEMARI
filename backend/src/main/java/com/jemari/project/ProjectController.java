
package com.jemari.project;

import com.jemari.common.dto.ApiResponse;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.project.dto.ProjectRequest;
import com.jemari.project.dto.ProjectResponse;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.servicepackage.repository.ServicePackageRepository;
import com.jemari.umkm.UmkmProfile;
import com.jemari.umkm.UmkmProfileRepository;
import com.jemari.user.UserPrincipal;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final UmkmProfileRepository umkmProfileRepository;
    private final ServicePackageRepository servicePackageRepository;

    public ProjectController(
            ProjectService projectService,
            UmkmProfileRepository umkmProfileRepository,
            ServicePackageRepository servicePackageRepository
    ) {
        this.projectService = projectService;
        this.umkmProfileRepository = umkmProfileRepository;
        this.servicePackageRepository = servicePackageRepository;
    }

    // Membuat proyek dari katalog (khusus UMKM)
    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<ProjectResponse>> createProject(
            @Valid @RequestBody ProjectRequest request,
            Authentication authentication
    ) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);

        ServicePackage servicePackage = servicePackageRepository
                .findById(request.getServicePackageId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Paket layanan tidak ditemukan"));

        Project created = projectService.createProjectFromCatalog(
                umkmProfile,
                servicePackage,
                request.getNotes()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Pesanan berhasil dibuat",
                        ProjectResponse.fromEntity(created)
                ));
    }

    // Melihat daftar proyek milik UMKM
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<ProjectResponse>>> getMyProjects(
            Authentication authentication
    ) {
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<ProjectResponse>>> getMyProjects(Authentication authentication) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);

        List<ProjectResponse> projects = projectService
                .getByUmkmProfileId(umkmProfile.getId())
                .stream()
                .map(ProjectResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(
                ApiResponse.ok("Daftar pesanan berhasil diambil", projects)
        );
    }

    // Melihat daftar proyek milik Freelancer
    @GetMapping("/freelancer/me")
    public ResponseEntity<ApiResponse<List<ProjectResponse>>> getMyFreelancerProjects(
            @AuthenticationPrincipal UserPrincipal principal,
            Authentication authentication
    ) {
        boolean isFreelancer = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_FREELANCER"));

        if (!isFreelancer) {
            throw new AccessDeniedException(
                    "Hanya akun Freelancer yang dapat mengakses fitur ini"
            );
        }

        List<ProjectResponse> projects = projectService
                .getByFreelancerId(principal.getId())
                .stream()
                .map(ProjectResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Daftar proyek Freelancer berhasil diambil",
                        projects
                )
        );
    }

    // Melihat detail proyek (khusus UMKM pemilik proyek)
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<ProjectResponse>> getProjectById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);

        Project project = projectService.getById(id);
        validateOwnership(project, umkmProfile);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Detail pesanan berhasil diambil",
                        ProjectResponse.fromEntity(project)
                )
        );
    }

    // Memperbarui catatan proyek (khusus UMKM pemilik proyek)
    @PatchMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<ProjectResponse>> updateNotes(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication authentication
    ) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);

        Project project = projectService.getById(id);
        validateOwnership(project, umkmProfile);

        String notes = body.get("notes");
        Project updated = projectService.updateNotes(id, notes);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Catatan pesanan berhasil diperbarui",
                        ProjectResponse.fromEntity(updated)
                )
        );
    }

    // Membatalkan proyek (khusus UMKM pemilik proyek)
    @PatchMapping("/{id}/cancel")
    @Transactional
    public ResponseEntity<ApiResponse<ProjectResponse>> cancelProject(
            @PathVariable Long id,
            Authentication authentication
    ) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);

        Project project = projectService.getById(id);
        validateOwnership(project, umkmProfile);

        Project cancelled = projectService.cancel(id);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Pesanan berhasil dibatalkan",
                        ProjectResponse.fromEntity(cancelled)
                )
        );
    }

    // Mengambil profil UMKM yang sedang login
    private UmkmProfile getCurrentUmkmProfile(
            Authentication authentication
    ) {
        String email = authentication.getName();

        return umkmProfileRepository.findByUserEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Hanya akun UMKM yang dapat mengakses fitur ini"
                        )
                );
    }

    // Memastikan proyek merupakan milik UMKM yang sedang login
    private void validateOwnership(
            Project project,
            UmkmProfile umkmProfile
    ) {
        if (!project.getUmkmProfile().getId().equals(umkmProfile.getId())) {
            throw new AccessDeniedException(
                    "Anda tidak memiliki akses ke pesanan ini"
            );
        }
    }
}