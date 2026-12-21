package com.jemari.review.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Entitas rating bintang dan ulasan UMKM terhadap proyek yang telah selesai (PBI-16, UC-16).
 */
@Entity
@Table(name = "project_reviews")
public class ProjectReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false, unique = true)
    private Long projectId;

    @Column(name = "umkm_user_id", nullable = false)
    private Long umkmUserId;

    @Column(name = "freelancer_user_id", nullable = false)
    private Long freelancerUserId;

    @Column(name = "freelancer_profile_id", nullable = false)
    private Long freelancerProfileId;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "rating", nullable = false, columnDefinition = "TINYINT")
    private Integer rating;

    @Column(name = "comment", columnDefinition = "TEXT", nullable = false)
    private String comment;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public ProjectReview() {
    }

    public ProjectReview(
            Long projectId,
            Long umkmUserId,
            Long freelancerUserId,
            Long freelancerProfileId,
            Integer rating,
            String comment) {
        this.projectId = projectId;
        this.umkmUserId = umkmUserId;
        this.freelancerUserId = freelancerUserId;
        this.freelancerProfileId = freelancerProfileId;
        this.rating = rating;
        this.comment = comment;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public Long getUmkmUserId() {
        return umkmUserId;
    }

    public void setUmkmUserId(Long umkmUserId) {
        this.umkmUserId = umkmUserId;
    }

    public Long getFreelancerUserId() {
        return freelancerUserId;
    }

    public void setFreelancerUserId(Long freelancerUserId) {
        this.freelancerUserId = freelancerUserId;
    }

    public Long getFreelancerProfileId() {
        return freelancerProfileId;
    }

    public void setFreelancerProfileId(Long freelancerProfileId) {
        this.freelancerProfileId = freelancerProfileId;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
