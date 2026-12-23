package com.jemari.project.dto;

import com.jemari.project.ProjectProgressNote;

import java.time.LocalDateTime;

public class ProgressNoteResponse {

    private Long id;
    private Long projectId;
    private Long freelancerUserId;
    private String freelancerName;
    private String title;
    private String description;
    private Integer progressPercentage;
    private String attachmentUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProgressNoteResponse() {
    }

    public ProgressNoteResponse(Long id,
                                Long projectId,
                                Long freelancerUserId,
                                String freelancerName,
                                String title,
                                String description,
                                Integer progressPercentage,
                                String attachmentUrl,
                                LocalDateTime createdAt,
                                LocalDateTime updatedAt) {
        this.id = id;
        this.projectId = projectId;
        this.freelancerUserId = freelancerUserId;
        this.freelancerName = freelancerName;
        this.title = title;
        this.description = description;
        this.progressPercentage = progressPercentage;
        this.attachmentUrl = attachmentUrl;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static ProgressNoteResponse fromEntity(ProjectProgressNote note, String freelancerName) {
        return new ProgressNoteResponse(
                note.getId(),
                note.getProject() != null ? note.getProject().getId() : null,
                note.getFreelancerUser() != null ? note.getFreelancerUser().getId() : null,
                freelancerName,
                note.getTitle(),
                note.getDescription(),
                note.getProgressPercentage(),
                note.getAttachmentUrl(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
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

    public Long getFreelancerUserId() {
        return freelancerUserId;
    }

    public void setFreelancerUserId(Long freelancerUserId) {
        this.freelancerUserId = freelancerUserId;
    }

    public String getFreelancerName() {
        return freelancerName;
    }

    public void setFreelancerName(String freelancerName) {
        this.freelancerName = freelancerName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getProgressPercentage() {
        return progressPercentage;
    }

    public void setProgressPercentage(Integer progressPercentage) {
        this.progressPercentage = progressPercentage;
    }

    public String getAttachmentUrl() {
        return attachmentUrl;
    }

    public void setAttachmentUrl(String attachmentUrl) {
        this.attachmentUrl = attachmentUrl;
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
