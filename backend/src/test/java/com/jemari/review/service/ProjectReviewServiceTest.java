package com.jemari.review.service;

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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectReviewServiceTest {

    @Mock
    private ProjectReviewRepository projectReviewRepository;

    @Mock
    private ProjectGateway projectGateway;

    @Mock
    private FreelancerProfileGateway freelancerProfileGateway;

    @InjectMocks
    private ProjectReviewService projectReviewService;

    private final Long projectId = 100L;
    private final Long reviewId = 500L;
    private final Long umkmUserId = 10L;
    private final Long otherUmkmUserId = 99L;
    private final Long freelancerUserId = 20L;
    private final Long freelancerProfileId = 200L;

    @Nested
    @DisplayName("Pengujian createReview")
    class CreateReviewTests {

        @Test
        @DisplayName("Berhasil membuat ulasan pada proyek berstatus SELESAI milik UMKM")
        void createReview_Success() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, umkmUserId, freelancerUserId, true);
            FreelancerProfileSnapshot profile = new FreelancerProfileSnapshot(
                    freelancerProfileId, freelancerUserId, "Budi Santoso");

            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));
            when(projectReviewRepository.existsByProjectId(projectId)).thenReturn(false);
            when(freelancerProfileGateway.findByUserId(freelancerUserId)).thenReturn(Optional.of(profile));
            when(projectReviewRepository.save(any(ProjectReview.class))).thenAnswer(invocation -> {
                ProjectReview entity = invocation.getArgument(0);
                entity.setId(reviewId);
                return entity;
            });

            ProjectReviewResponse response = projectReviewService.createReview(
                    projectId,
                    umkmUserId,
                    new CreateProjectReviewRequest(5, "  Hasil desain sangat memuaskan!  ")
            );

            assertEquals(reviewId, response.id());
            assertEquals(projectId, response.projectId());
            assertEquals(umkmUserId, response.umkmUserId());
            assertEquals(freelancerUserId, response.freelancerUserId());
            assertEquals(freelancerProfileId, response.freelancerProfileId());
            assertEquals(5, response.rating());
            assertEquals("Hasil desain sangat memuaskan!", response.comment());

            ArgumentCaptor<ProjectReview> captor = ArgumentCaptor.forClass(ProjectReview.class);
            verify(projectReviewRepository).save(captor.capture());
            assertEquals("Hasil desain sangat memuaskan!", captor.getValue().getComment());
        }

        @Test
        @DisplayName("Gagal 404 jika proyek tidak ditemukan")
        void createReview_ProjectNotFound() {
            when(projectGateway.getProject(projectId)).thenReturn(Optional.empty());

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(5, "Bagus"))
            );

            assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
            verifyNoInteractions(projectReviewRepository, freelancerProfileGateway);
        }

        @Test
        @DisplayName("Gagal 403 jika UMKM bukan pemilik proyek")
        void createReview_NotOwner_Forbidden() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, otherUmkmUserId, freelancerUserId, true);
            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));

            AppException ex = assertThrows(AppException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(5, "Bagus"))
            );

            assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
            verifyNoInteractions(projectReviewRepository, freelancerProfileGateway);
        }

        @Test
        @DisplayName("Gagal 400 jika proyek belum berstatus SELESAI")
        void createReview_NotCompleted_BadRequest() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, umkmUserId, freelancerUserId, false);
            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));

            AppException ex = assertThrows(AppException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(5, "Bagus"))
            );

            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            assertTrue(ex.getMessage().contains("SELESAI"));
            verify(projectReviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("Gagal 409 jika proyek sudah pernah diberi ulasan")
        void createReview_Duplicate_Conflict() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, umkmUserId, freelancerUserId, true);
            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));
            when(projectReviewRepository.existsByProjectId(projectId)).thenReturn(true);

            AppException ex = assertThrows(AppException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(5, "Bagus"))
            );

            assertEquals(HttpStatus.CONFLICT, ex.getStatus());
            verify(projectReviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("Gagal 400 jika rating null atau di luar 1-5")
        void createReview_InvalidRating() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, umkmUserId, freelancerUserId, true);
            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));
            when(projectReviewRepository.existsByProjectId(projectId)).thenReturn(false);

            AppException exNull = assertThrows(AppException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(null, "Bagus"))
            );
            assertEquals(HttpStatus.BAD_REQUEST, exNull.getStatus());
            assertTrue(exNull.getErrors().get(0).getMessage().contains("Bintang harus dipilih"));

            AppException exHigh = assertThrows(AppException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(6, "Bagus"))
            );
            assertEquals(HttpStatus.BAD_REQUEST, exHigh.getStatus());
            assertTrue(exHigh.getErrors().get(0).getMessage().contains("Bintang harus dipilih"));
        }

        @Test
        @DisplayName("Gagal 400 jika ulasan kosong, hanya spasi, atau melebihi 1000 karakter")
        void createReview_InvalidComment() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, umkmUserId, freelancerUserId, true);
            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));
            when(projectReviewRepository.existsByProjectId(projectId)).thenReturn(false);

            AppException exBlank = assertThrows(AppException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(4, "   "))
            );
            assertEquals(HttpStatus.BAD_REQUEST, exBlank.getStatus());
            assertEquals("Ulasan harus diisi", exBlank.getErrors().get(0).getMessage());

            String tooLong = "a".repeat(1001);
            AppException exTooLong = assertThrows(AppException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(4, tooLong))
            );
            assertEquals(HttpStatus.BAD_REQUEST, exTooLong.getStatus());
            assertTrue(exTooLong.getErrors().get(0).getMessage().contains("1000"));
        }

        @Test
        @DisplayName("Gagal 400 jika profil freelancer proyek tidak ditemukan")
        void createReview_FreelancerProfileNotFound() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, umkmUserId, freelancerUserId, true);
            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));
            when(projectReviewRepository.existsByProjectId(projectId)).thenReturn(false);
            when(freelancerProfileGateway.findByUserId(freelancerUserId)).thenReturn(Optional.empty());

            AppException ex = assertThrows(AppException.class, () ->
                    projectReviewService.createReview(projectId, umkmUserId, new CreateProjectReviewRequest(5, "Mantap"))
            );

            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            verify(projectReviewRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Pengujian getReviewByProject, updateReview, deleteReview, dan query freelancer")
    class ReadUpdateDeleteTests {

        @Test
        @DisplayName("getReviewByProject mengembalikan reviewed=false jika proyek belum diulas")
        void getReviewByProject_NotReviewedYet() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, umkmUserId, freelancerUserId, true);
            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));
            when(projectReviewRepository.findByProjectId(projectId)).thenReturn(Optional.empty());

            ProjectReviewStatusResponse status = projectReviewService.getReviewByProject(projectId, umkmUserId);

            assertEquals(projectId, status.projectId());
            assertFalse(status.reviewed());
            assertNull(status.review());
        }

        @Test
        @DisplayName("getReviewByProject mengembalikan reviewed=true beserta detail ulasan")
        void getReviewByProject_Reviewed() {
            ProjectSnapshot project = new ProjectSnapshot(projectId, umkmUserId, freelancerUserId, true);
            ProjectReview review = buildReview(reviewId, 4, "Cepat dan rapi");
            when(projectGateway.getProject(projectId)).thenReturn(Optional.of(project));
            when(projectReviewRepository.findByProjectId(projectId)).thenReturn(Optional.of(review));

            ProjectReviewStatusResponse status = projectReviewService.getReviewByProject(projectId, umkmUserId);

            assertTrue(status.reviewed());
            assertNotNull(status.review());
            assertEquals(4, status.review().rating());
        }

        @Test
        @DisplayName("updateReview berhasil mengubah rating dan ulasan oleh pemilik")
        void updateReview_Success() {
            ProjectReview review = buildReview(reviewId, 4, "Awalnya bagus");
            when(projectReviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
            when(projectReviewRepository.save(any(ProjectReview.class))).thenAnswer(inv -> inv.getArgument(0));

            ProjectReviewResponse response = projectReviewService.updateReview(
                    reviewId,
                    umkmUserId,
                    new UpdateProjectReviewRequest(5, "  Setelah revisi jadi sempurna  ")
            );

            assertEquals(5, response.rating());
            assertEquals("Setelah revisi jadi sempurna", response.comment());
        }

        @Test
        @DisplayName("updateReview ditolak 403 jika bukan pemilik ulasan")
        void updateReview_NotOwner_Forbidden() {
            ProjectReview review = buildReview(reviewId, 4, "Awalnya bagus");
            when(projectReviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

            AppException ex = assertThrows(AppException.class, () ->
                    projectReviewService.updateReview(reviewId, otherUmkmUserId, new UpdateProjectReviewRequest(2, "Ubah"))
            );

            assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
            verify(projectReviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("deleteReview menghapus ulasan milik UMKM")
        void deleteReview_Success() {
            ProjectReview review = buildReview(reviewId, 5, "Bagus");
            when(projectReviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

            projectReviewService.deleteReview(reviewId, umkmUserId);

            verify(projectReviewRepository).delete(review);
        }

        @Test
        @DisplayName("deleteReview ditolak 403 jika bukan pemilik ulasan")
        void deleteReview_NotOwner_Forbidden() {
            ProjectReview review = buildReview(reviewId, 5, "Bagus");
            when(projectReviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

            AppException ex = assertThrows(AppException.class, () ->
                    projectReviewService.deleteReview(reviewId, otherUmkmUserId)
            );

            assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
            verify(projectReviewRepository, never()).delete(any());
        }

        @Test
        @DisplayName("getReviewsByFreelancer menghitung averageRating 2 desimal dan totalReviews")
        void getReviewsByFreelancer_WithReviews() {
            List<ProjectReview> reviews = List.of(
                    buildReview(1L, 5, "Sempurna"),
                    buildReview(2L, 4, "Bagus"),
                    buildReview(3L, 4, "Rapi")
            );
            when(projectReviewRepository.findByFreelancerProfileIdOrderByCreatedAtDesc(freelancerProfileId))
                    .thenReturn(reviews);
            when(projectReviewRepository.countByFreelancerProfileId(freelancerProfileId)).thenReturn(3L);
            when(projectReviewRepository.findAverageRatingByFreelancerProfileId(freelancerProfileId))
                    .thenReturn(4.3333333);

            FreelancerReviewsResponse response = projectReviewService.getReviewsByFreelancer(freelancerProfileId);

            assertEquals(freelancerProfileId, response.freelancerProfileId());
            assertEquals(4.33, response.averageRating());
            assertEquals(3L, response.totalReviews());
            assertEquals(3, response.reviews().size());
        }

        @Test
        @DisplayName("getReviewsByFreelancer mengembalikan 0.0 jika belum ada ulasan")
        void getReviewsByFreelancer_Empty() {
            when(projectReviewRepository.findByFreelancerProfileIdOrderByCreatedAtDesc(freelancerProfileId))
                    .thenReturn(List.of());
            when(projectReviewRepository.countByFreelancerProfileId(freelancerProfileId)).thenReturn(0L);

            FreelancerReviewsResponse response = projectReviewService.getReviewsByFreelancer(freelancerProfileId);

            assertEquals(0.0, response.averageRating());
            assertEquals(0L, response.totalReviews());
            assertTrue(response.reviews().isEmpty());
        }

        @Test
        @DisplayName("getReviewById melempar 404 jika ulasan tidak ditemukan")
        void getReviewById_NotFound() {
            when(projectReviewRepository.findById(reviewId)).thenReturn(Optional.empty());

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () ->
                    projectReviewService.getReviewById(reviewId)
            );

            assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        }
    }

    private ProjectReview buildReview(Long id, Integer rating, String comment) {
        ProjectReview review = new ProjectReview(
                projectId,
                umkmUserId,
                freelancerUserId,
                freelancerProfileId,
                rating,
                comment
        );
        review.setId(id);
        return review;
    }
}
