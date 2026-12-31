package com.jemari.review.dto;

/**
 * DTO respons status keberadaan ulasan untuk suatu proyek milik UMKM.
 */
public record ProjectReviewStatusResponse(
        Long projectId,
        boolean reviewed,
        ProjectReviewResponse review
) {
}
