package com.jemari.review.repository;

import com.jemari.review.entity.ProjectReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository JPA untuk mengakses data {@link ProjectReview} pada tabel {@code project_reviews}.
 */
@Repository
public interface ProjectReviewRepository extends JpaRepository<ProjectReview, Long> {

    Optional<ProjectReview> findByProjectId(Long projectId);

    boolean existsByProjectId(Long projectId);

    List<ProjectReview> findByFreelancerProfileIdOrderByCreatedAtDesc(Long freelancerProfileId);

    @Query("SELECT COALESCE(AVG(r.rating), 0.0) FROM ProjectReview r WHERE r.freelancerProfileId = :freelancerProfileId")
    Double findAverageRatingByFreelancerProfileId(@Param("freelancerProfileId") Long freelancerProfileId);

    long countByFreelancerProfileId(Long freelancerProfileId);

    @Query("SELECT r.projectId FROM ProjectReview r WHERE r.projectId IN :projectIds")
    List<Long> findReviewedProjectIds(@Param("projectIds") Collection<Long> projectIds);
}
