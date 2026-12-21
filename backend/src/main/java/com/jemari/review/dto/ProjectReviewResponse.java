package com.jemari.review.dto;

import com.jemari.review.entity.ProjectReview;

import java.time.LocalDateTime;

/**
 * DTO respons detail satu ulasan proyek.
 */
public record ProjectReviewResponse(
        Long id,
        Long projectId,
        Long umkmUserId,
        Long freelancerUserId,
        Long freelancerProfileId,
        Integer rating,
        String comment,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProjectReviewResponse fromEntity(ProjectReview entity) {
        return new ProjectReviewResponse(
                entity.getId(),
                entity.getProjectId(),
                entity.getUmkmUserId(),
                entity.getFreelancerUserId(),
                entity.getFreelancerProfileId(),
                entity.getRating(),
                entity.getComment(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
