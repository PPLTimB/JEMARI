package com.jemari.project.dto;

import com.jemari.project.Project;
import com.jemari.project.ProjectStatus;
import org.hibernate.Hibernate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProjectResponse {

    private Long id;
    private Long umkmProfileId;
    private String umkmBusinessName;
    private Long servicePackageId;
    private String servicePackageTitle;
    private String servicePackageCategory;
    private Long applicationId;
    private BigDecimal price;
    private String notes;
    private ProjectStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProjectResponse() {
    }

    public static ProjectResponse fromEntity(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setId(project.getId());
        if (project.getUmkmProfile() != null) {
            response.setUmkmProfileId(project.getUmkmProfile().getId());
            if (Hibernate.isInitialized(project.getUmkmProfile())) {
                response.setUmkmBusinessName(project.getUmkmProfile().getBusinessName());
            }
        }
        if (project.getServicePackage() != null) {
            response.setServicePackageId(project.getServicePackage().getId());
            if (Hibernate.isInitialized(project.getServicePackage())) {
                response.setServicePackageTitle(project.getServicePackage().getTitle());
                response.setServicePackageCategory(project.getServicePackage().getCategory());
            }
        }
        response.setApplicationId(project.getApplication() != null ? project.getApplication().getId() : null);
        response.setPrice(project.getPrice());
        response.setNotes(project.getNotes());
        response.setStatus(project.getStatus());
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
