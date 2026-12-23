package com.jemari.project.dto;

import com.jemari.project.Project;
import com.jemari.project.ProjectProgressNote;
import com.jemari.project.ProjectStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProjectSummaryResponse {

    private Long id;
    private Long umkmProfileId;
    private String umkmBusinessName;
    private String umkmCategory;
    private Long servicePackageId;
    private String servicePackageTitle;
    private String servicePackageCategory;
    private Long applicationId;
    private String freelancerName;
    private BigDecimal price;
    private String notes;
    private ProjectStatus status;
    private long progressCount;
    private Integer latestProgressPercentage;
    private String latestProgressTitle;
    private LocalDateTime latestProgressAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProjectSummaryResponse() {
    }

    public static ProjectSummaryResponse fromEntity(Project project,
                                                    String freelancerName,
                                                    long progressCount,
                                                    ProjectProgressNote latestNote) {
        ProjectSummaryResponse response = new ProjectSummaryResponse();
        response.setId(project.getId());
        if (project.getUmkmProfile() != null) {
            response.setUmkmProfileId(project.getUmkmProfile().getId());
            response.setUmkmBusinessName(project.getUmkmProfile().getBusinessName());
            response.setUmkmCategory(project.getUmkmProfile().getCategory());
        }
        if (project.getServicePackage() != null) {
            response.setServicePackageId(project.getServicePackage().getId());
            response.setServicePackageTitle(project.getServicePackage().getTitle());
            response.setServicePackageCategory(project.getServicePackage().getCategory());
        }
        if (project.getApplication() != null) {
            response.setApplicationId(project.getApplication().getId());
        }
        response.setFreelancerName(freelancerName);
        response.setPrice(project.getPrice());
        response.setNotes(project.getNotes());
        response.setStatus(project.getStatus());
        response.setProgressCount(progressCount);
        if (latestNote != null) {
            response.setLatestProgressPercentage(latestNote.getProgressPercentage());
            response.setLatestProgressTitle(latestNote.getTitle());
            response.setLatestProgressAt(latestNote.getCreatedAt());
        } else {
            response.setLatestProgressPercentage(0);
        }
        response.setCreatedAt(project.getCreatedAt());
        response.setUpdatedAt(project.getUpdatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUmkmProfileId() {
        return umkmProfileId;
    }

    public void setUmkmProfileId(Long umkmProfileId) {
        this.umkmProfileId = umkmProfileId;
    }

    public String getUmkmBusinessName() {
        return umkmBusinessName;
    }

    public void setUmkmBusinessName(String umkmBusinessName) {
        this.umkmBusinessName = umkmBusinessName;
    }

    public String getUmkmCategory() {
        return umkmCategory;
    }

    public void setUmkmCategory(String umkmCategory) {
        this.umkmCategory = umkmCategory;
    }

    public Long getServicePackageId() {
        return servicePackageId;
    }

    public void setServicePackageId(Long servicePackageId) {
        this.servicePackageId = servicePackageId;
    }

    public String getServicePackageTitle() {
        return servicePackageTitle;
    }

    public void setServicePackageTitle(String servicePackageTitle) {
        this.servicePackageTitle = servicePackageTitle;
    }

    public String getServicePackageCategory() {
        return servicePackageCategory;
    }

    public void setServicePackageCategory(String servicePackageCategory) {
        this.servicePackageCategory = servicePackageCategory;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getFreelancerName() {
        return freelancerName;
    }

    public void setFreelancerName(String freelancerName) {
        this.freelancerName = freelancerName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
    }

    public long getProgressCount() {
        return progressCount;
    }

    public void setProgressCount(long progressCount) {
        this.progressCount = progressCount;
    }

    public Integer getLatestProgressPercentage() {
        return latestProgressPercentage;
    }

    public void setLatestProgressPercentage(Integer latestProgressPercentage) {
        this.latestProgressPercentage = latestProgressPercentage;
    }

    public String getLatestProgressTitle() {
        return latestProgressTitle;
    }

    public void setLatestProgressTitle(String latestProgressTitle) {
        this.latestProgressTitle = latestProgressTitle;
    }

    public LocalDateTime getLatestProgressAt() {
        return latestProgressAt;
    }

    public void setLatestProgressAt(LocalDateTime latestProgressAt) {
        this.latestProgressAt = latestProgressAt;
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
