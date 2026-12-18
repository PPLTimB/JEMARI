package com.jemari.review.service;

import com.jemari.common.dto.ErrorDetail;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.review.dto.CreateProjectReviewRequest;
import com.jemari.review.dto.FreelancerReviewsResponse;
import com.jemari.review.dto.ProjectReviewResponse;
import com.jemari.review.dto.ProjectReviewStatusResponse;
import com.jemari.review.dto.UpdateProjectReviewRequest;
import com.jemari.review.entity.ProjectReview;
import com.jemari.review.gateway.FreelancerProfileGateway;
import com.jemari.review.gateway.FreelancerProfileGateway.FreelancerProfileSnapshot;
import com.jemari.review.gateway.ProjectGateway;
import com.jemari.review.gateway.ProjectGateway.ProjectSnapshot;
import com.jemari.review.repository.ProjectReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * Service pengelola pembuatan, pembacaan, pembaruan, dan penghapusan rating bintang serta ulasan
 * pada proyek selesai oleh UMKM (PBI-16, UC-16).
 */
@Service
public class ProjectReviewService {

    static final int MIN_RATING = 1;
    static final int MAX_RATING = 5;

    // ASUMSI SEMENTARA: batas panjang ulasan 1000 karakter (menunggu konfirmasi PM).
    static final int MAX_COMMENT_LENGTH = 1000;

    private final ProjectReviewRepository projectReviewRepository;
    private final ProjectGateway projectGateway;
    private final FreelancerProfileGateway freelancerProfileGateway;

    public ProjectReviewService(
            ProjectReviewRepository projectReviewRepository,
            ProjectGateway projectGateway,
            FreelancerProfileGateway freelancerProfileGateway) {
        this.projectReviewRepository = projectReviewRepository;
        this.projectGateway = projectGateway;
        this.freelancerProfileGateway = freelancerProfileGateway;
    }

    /**
     * Membuat rating bintang dan ulasan baru untuk proyek berstatus SELESAI milik UMKM.
     */
    @Transactional
    public ProjectReviewResponse createReview(Long projectId, Long umkmUserId, CreateProjectReviewRequest request) {
        ProjectSnapshot project = validateProjectOwnership(projectId, umkmUserId);

        if (!project.completed()) {
            throw new AppException(
                    "Ulasan hanya dapat diberikan pada proyek yang berstatus SELESAI",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("status", "Status proyek saat ini bukan SELESAI"))
            );
        }

        if (projectReviewRepository.existsByProjectId(projectId)) {
            throw new AppException(
                    "Proyek ini sudah pernah diberi ulasan",
                    HttpStatus.CONFLICT,
                    List.of(new ErrorDetail("projectId", "Satu proyek hanya boleh memiliki satu ulasan"))
            );
        }

        Integer rating = validateRating(request != null ? request.rating() : null);
        String comment = validateAndNormalizeComment(request != null ? request.comment() : null);

        FreelancerProfileSnapshot freelancerProfile = freelancerProfileGateway
                .findByUserId(project.freelancerUserId())
                .orElseThrow(() -> new AppException(
                        "Profil freelancer untuk proyek ini belum tersedia sehingga ulasan tidak dapat disimpan",
                        HttpStatus.BAD_REQUEST,
                        List.of(new ErrorDetail("freelancerProfileId", "Profil freelancer tidak ditemukan"))
                ));

        ProjectReview review = new ProjectReview(
                projectId,
                umkmUserId,
                freelancerProfile.freelancerUserId(),
                freelancerProfile.freelancerProfileId(),
                rating,
                comment
        );

        ProjectReview saved = projectReviewRepository.save(review);

        // TODO: Kirim notifikasi ke freelancer melalui NotificationService milik Clavin (PBI-25) setelah tersedia di develop.
        return ProjectReviewResponse.fromEntity(saved);
    }

    /**
     * Memeriksa status dan mengambil ulasan proyek milik UMKM yang login.
     */
    @Transactional(readOnly = true)
    public ProjectReviewStatusResponse getReviewByProject(Long projectId, Long umkmUserId) {
        validateProjectOwnership(projectId, umkmUserId);

        Optional<ProjectReview> existing = projectReviewRepository.findByProjectId(projectId);
        return existing
                .map(review -> new ProjectReviewStatusResponse(projectId, true, ProjectReviewResponse.fromEntity(review)))
                .orElseGet(() -> new ProjectReviewStatusResponse(projectId, false, null));
    }

    /**
     * Memperbarui rating bintang dan teks ulasan milik UMKM pembuat ulasan.
     *
     * <p>// ASUMSI SEMENTARA: ubah ulasan boleh mengubah rating dan teks tanpa batas waktu (menunggu konfirmasi PM).
     */
    @Transactional
    public ProjectReviewResponse updateReview(Long reviewId, Long umkmUserId, UpdateProjectReviewRequest request) {
        ProjectReview review = getOwnedReview(reviewId, umkmUserId);

        Integer rating = validateRating(request != null ? request.rating() : null);
        String comment = validateAndNormalizeComment(request != null ? request.comment() : null);

        review.setRating(rating);
        review.setComment(comment);

        ProjectReview updated = projectReviewRepository.save(review);
        return ProjectReviewResponse.fromEntity(updated);
    }

    /**
     * Menghapus ulasan milik UMKM pembuat ulasan.
     *
     * <p>// ASUMSI SEMENTARA: hapus = hard delete, rata-rata dihitung dari ulasan yang masih ada,
     * dan UMKM boleh membuat ulasan baru untuk proyek yang sama setelah dihapus (menunggu konfirmasi PM).
     */
    @Transactional
    public void deleteReview(Long reviewId, Long umkmUserId) {
        ProjectReview review = getOwnedReview(reviewId, umkmUserId);
        projectReviewRepository.delete(review);
    }

    /**
     * Mengambil daftar ulasan beserta rata-rata rating dan jumlah total ulasan berdasarkan freelancer_profiles.id.
     */
    @Transactional(readOnly = true)
    public FreelancerReviewsResponse getReviewsByFreelancer(Long freelancerProfileId) {
        List<ProjectReviewResponse> reviews = projectReviewRepository
                .findByFreelancerProfileIdOrderByCreatedAtDesc(freelancerProfileId)
                .stream()
                .map(ProjectReviewResponse::fromEntity)
                .toList();

        long totalReviews = projectReviewRepository.countByFreelancerProfileId(freelancerProfileId);
        double averageRating = 0.0;
        if (totalReviews > 0) {
            Double rawAverage = projectReviewRepository.findAverageRatingByFreelancerProfileId(freelancerProfileId);
            double value = rawAverage != null ? rawAverage : 0.0;
            averageRating = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
        }

        return new FreelancerReviewsResponse(freelancerProfileId, averageRating, totalReviews, reviews);
    }

    /**
     * Mengambil detail satu ulasan berdasarkan ID ulasan.
     */
    @Transactional(readOnly = true)
    public ProjectReviewResponse getReviewById(Long reviewId) {
        ProjectReview review = findReviewOrThrow(reviewId);
        return ProjectReviewResponse.fromEntity(review);
    }

    private ProjectSnapshot validateProjectOwnership(Long projectId, Long umkmUserId) {
        ProjectSnapshot project = projectGateway.getProject(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Proyek dengan ID " + projectId + " tidak ditemukan"
                ));

        if (project.umkmUserId() == null || !project.umkmUserId().equals(umkmUserId)) {
            throw new AppException(
                    "Anda tidak memiliki akses terhadap proyek ini",
                    HttpStatus.FORBIDDEN
            );
        }

        return project;
    }

    private ProjectReview findReviewOrThrow(Long reviewId) {
        return projectReviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ulasan dengan ID " + reviewId + " tidak ditemukan"
                ));
    }

    private ProjectReview getOwnedReview(Long reviewId, Long umkmUserId) {
        ProjectReview review = findReviewOrThrow(reviewId);

        if (!review.getUmkmUserId().equals(umkmUserId)) {
            throw new AppException(
                    "Anda tidak memiliki akses terhadap ulasan ini",
                    HttpStatus.FORBIDDEN
            );
        }

        return review;
    }

    private Integer validateRating(Integer rating) {
        if (rating == null || rating < MIN_RATING || rating > MAX_RATING) {
            throw new AppException(
                    "Validasi input gagal",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("rating", "Bintang harus dipilih (1 sampai 5)"))
            );
        }
        return rating;
    }

    private String validateAndNormalizeComment(String rawComment) {
        if (rawComment == null || rawComment.trim().isEmpty()) {
            throw new AppException(
                    "Validasi input gagal",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("comment", "Ulasan harus diisi"))
            );
        }

        String trimmed = rawComment.trim();
        if (trimmed.length() > MAX_COMMENT_LENGTH) {
            throw new AppException(
                    "Validasi input gagal",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("comment", "Ulasan maksimal 1000 karakter"))
            );
        }

        return trimmed;
    }
}
