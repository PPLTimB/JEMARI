package com.jemari.review.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.common.exception.AppException;
import com.jemari.review.dto.CreateProjectReviewRequest;
import com.jemari.review.dto.FreelancerReviewsResponse;
import com.jemari.review.dto.ProjectReviewResponse;
import com.jemari.review.dto.ProjectReviewStatusResponse;
import com.jemari.review.dto.UpdateProjectReviewRequest;
import com.jemari.review.service.ProjectReviewService;
import com.jemari.user.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller endpoint rating bintang dan ulasan proyek selesai (PBI-16, UC-16).
 */
@RestController
public class ProjectReviewController {

    private final ProjectReviewService projectReviewService;

    public ProjectReviewController(ProjectReviewService projectReviewService) {
        this.projectReviewService = projectReviewService;
    }

    /**
     * Membuat rating dan ulasan baru pada proyek berstatus SELESAI milik UMKM.
     */
    @PostMapping("/api/umkm/projects/{projectId}/reviews")
    @PreAuthorize("hasRole('UMKM')")
    public ResponseEntity<ApiResponse<ProjectReviewResponse>> createReview(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateProjectReviewRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        ProjectReviewResponse response = projectReviewService.createReview(projectId, umkmUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Ulasan proyek berhasil disimpan", response));
    }

    /**
     * Mengambil status dan data ulasan untuk proyek milik UMKM (untuk menonaktifkan tombol jika sudah diulas).
     */
    @GetMapping("/api/umkm/projects/{projectId}/reviews")
    @PreAuthorize("hasRole('UMKM')")
    public ResponseEntity<ApiResponse<ProjectReviewStatusResponse>> getReviewByProject(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        ProjectReviewStatusResponse response = projectReviewService.getReviewByProject(projectId, umkmUserId);
        String message = response.reviewed() ? "Ulasan proyek berhasil diambil" : "Proyek belum memiliki ulasan";
        return ResponseEntity.ok(ApiResponse.ok(message, response));
    }

    /**
     * Memperbarui rating dan ulasan milik UMKM.
     */
    @PutMapping("/api/umkm/reviews/{reviewId}")
    @PreAuthorize("hasRole('UMKM')")
    public ResponseEntity<ApiResponse<ProjectReviewResponse>> updateReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody UpdateProjectReviewRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        ProjectReviewResponse response = projectReviewService.updateReview(reviewId, umkmUserId, request);
        return ResponseEntity.ok(ApiResponse.ok("Ulasan proyek berhasil diperbarui", response));
    }

    /**
     * Menghapus ulasan milik UMKM.
     */
    @DeleteMapping("/api/umkm/reviews/{reviewId}")
    @PreAuthorize("hasRole('UMKM')")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
            @PathVariable Long reviewId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        projectReviewService.deleteReview(reviewId, umkmUserId);
        return ResponseEntity.ok(ApiResponse.ok("Ulasan proyek berhasil dihapus", null));
    }

    /**
     * Mengambil daftar ulasan dan rata-rata rating freelancer berdasarkan freelancer_profiles.id.
     * Hanya dapat diakses oleh pengguna yang sudah login.
     */
    @GetMapping("/api/reviews/freelancer/{freelancerProfileId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<FreelancerReviewsResponse>> getReviewsByFreelancer(
            @PathVariable Long freelancerProfileId) {
        FreelancerReviewsResponse response = projectReviewService.getReviewsByFreelancer(freelancerProfileId);
        return ResponseEntity.ok(ApiResponse.ok("Daftar ulasan freelancer berhasil diambil", response));
    }

    /**
     * Mengambil detail satu ulasan berdasarkan ID ulasan.
     * Hanya dapat diakses oleh pengguna yang sudah login.
     */
    @GetMapping("/api/reviews/{reviewId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ProjectReviewResponse>> getReviewById(@PathVariable Long reviewId) {
        ProjectReviewResponse response = projectReviewService.getReviewById(reviewId);
        return ResponseEntity.ok(ApiResponse.ok("Detail ulasan berhasil diambil", response));
    }

    private Long extractUmkmUserId(UserPrincipal principal) {
        if (principal == null || principal.getId() == null) {
            throw new AppException("Pengguna tidak terautentikasi", HttpStatus.UNAUTHORIZED);
        }
        boolean isUmkm = principal.getAuthorities() != null
                && principal.getAuthorities().stream()
                        .anyMatch(authority -> "ROLE_UMKM".equals(authority.getAuthority()));
        if (!isUmkm) {
            throw new AppException(
                    "Hanya pengguna dengan peran UMKM yang dapat mengelola ulasan proyek",
                    HttpStatus.FORBIDDEN
            );
        }
        return principal.getId();
    }
}
