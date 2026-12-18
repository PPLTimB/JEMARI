package com.jemari.review.dto;

import java.util.List;

/**
 * DTO respons daftar ulasan beserta ringkasan rata-rata rating per freelancer.
 */
public record FreelancerReviewsResponse(
        Long freelancerProfileId,
        Double averageRating,
        long totalReviews,
        List<ProjectReviewResponse> reviews
) {
}
