package com.jemari.monitoring.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class MonitoringItemResponse {

    // Umum
    private MonitoringItemType itemType;
    private Long id;
    private String title;
    private String category;
    private String rawStatus;
    private MonitoringStatus monitoringStatus;
    private String monitoringLabel;
    private Integer progressStep;
    private BigDecimal amount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Khusus REQUEST
    private LocalDate deadline;
    @JsonProperty("isActive")
    private Boolean isActive;
    @JsonProperty("isOverdue")
    private Boolean isOverdue;
    private Long totalApplicants;
    private Long totalAllApplicants;
    private Long pendingApplicants;
    private Long acceptedApplicants;
    private Long rejectedApplicants;
    private Long withdrawnApplicants;
    private Long linkedProjectId;
    private String linkedProjectStatus;
    private String linkedProjectLabel;

    // Khusus PROJECT
    private Long servicePackageId;
    private String servicePackageName;
    private Long applicationId;
    private Long linkedRequestId;
    private String linkedRequestTitle;
    private String notes;
    private Boolean hasWorkApproval;
    private LocalDateTime workApprovedAt;
    private BigDecimal workApprovalAmountReleased;
    private Integer activeRevisionsCount;
    private Boolean hasReview;

    public MonitoringItemResponse() {
    }

    public MonitoringItemType getItemType() {
        return itemType;
    }

    public void setItemType(MonitoringItemType itemType) {
        this.itemType = itemType;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getRawStatus() {
        return rawStatus;
    }

    public void setRawStatus(String rawStatus) {
        this.rawStatus = rawStatus;
    }

    public MonitoringStatus getMonitoringStatus() {
        return monitoringStatus;
    }

    public void setMonitoringStatus(MonitoringStatus monitoringStatus) {
        this.monitoringStatus = monitoringStatus;
    }

    public String getMonitoringLabel() {
        return monitoringLabel;
    }

    public void setMonitoringLabel(String monitoringLabel) {
        this.monitoringLabel = monitoringLabel;
    }

    public Integer getProgressStep() {
        return progressStep;
    }

    public void setProgressStep(Integer progressStep) {
        this.progressStep = progressStep;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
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

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    @JsonProperty("isActive")
    public Boolean getIsActive() {
        return isActive;
    }

    @JsonProperty("isActive")
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    @JsonProperty("isOverdue")
    public Boolean getIsOverdue() {
        return isOverdue;
    }

    @JsonProperty("isOverdue")
    public void setIsOverdue(Boolean isOverdue) {
        this.isOverdue = isOverdue;
    }

    public Long getTotalApplicants() {
        return totalApplicants;
    }

    public void setTotalApplicants(Long totalApplicants) {
        this.totalApplicants = totalApplicants;
    }

    public Long getTotalAllApplicants() {
        return totalAllApplicants;
    }

    public void setTotalAllApplicants(Long totalAllApplicants) {
        this.totalAllApplicants = totalAllApplicants;
    }

    public Long getPendingApplicants() {
        return pendingApplicants;
    }

    public void setPendingApplicants(Long pendingApplicants) {
        this.pendingApplicants = pendingApplicants;
    }

    public Long getAcceptedApplicants() {
        return acceptedApplicants;
    }

    public void setAcceptedApplicants(Long acceptedApplicants) {
        this.acceptedApplicants = acceptedApplicants;
    }

    public Long getRejectedApplicants() {
        return rejectedApplicants;
    }

    public void setRejectedApplicants(Long rejectedApplicants) {
        this.rejectedApplicants = rejectedApplicants;
    }

    public Long getWithdrawnApplicants() {
        return withdrawnApplicants;
    }

    public void setWithdrawnApplicants(Long withdrawnApplicants) {
        this.withdrawnApplicants = withdrawnApplicants;
    }

    public Long getLinkedProjectId() {
        return linkedProjectId;
    }

    public void setLinkedProjectId(Long linkedProjectId) {
        this.linkedProjectId = linkedProjectId;
    }

    public String getLinkedProjectStatus() {
        return linkedProjectStatus;
    }

    public void setLinkedProjectStatus(String linkedProjectStatus) {
        this.linkedProjectStatus = linkedProjectStatus;
    }

    public String getLinkedProjectLabel() {
        return linkedProjectLabel;
    }

    public void setLinkedProjectLabel(String linkedProjectLabel) {
        this.linkedProjectLabel = linkedProjectLabel;
    }

    public Long getServicePackageId() {
        return servicePackageId;
    }

    public void setServicePackageId(Long servicePackageId) {
        this.servicePackageId = servicePackageId;
    }

    public String getServicePackageName() {
        return servicePackageName;
    }

    public void setServicePackageName(String servicePackageName) {
        this.servicePackageName = servicePackageName;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getLinkedRequestId() {
        return linkedRequestId;
    }

    public void setLinkedRequestId(Long linkedRequestId) {
        this.linkedRequestId = linkedRequestId;
    }

    public String getLinkedRequestTitle() {
        return linkedRequestTitle;
    }

    public void setLinkedRequestTitle(String linkedRequestTitle) {
        this.linkedRequestTitle = linkedRequestTitle;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Boolean getHasWorkApproval() {
        return hasWorkApproval;
    }

    public void setHasWorkApproval(Boolean hasWorkApproval) {
        this.hasWorkApproval = hasWorkApproval;
    }

    public LocalDateTime getWorkApprovedAt() {
        return workApprovedAt;
    }

    public void setWorkApprovedAt(LocalDateTime workApprovedAt) {
        this.workApprovedAt = workApprovedAt;
    }

    public BigDecimal getWorkApprovalAmountReleased() {
        return workApprovalAmountReleased;
    }

    public void setWorkApprovalAmountReleased(BigDecimal workApprovalAmountReleased) {
        this.workApprovalAmountReleased = workApprovalAmountReleased;
    }

    public Integer getActiveRevisionsCount() {
        return activeRevisionsCount;
    }

    public void setActiveRevisionsCount(Integer activeRevisionsCount) {
        this.activeRevisionsCount = activeRevisionsCount;
    }

    public Boolean getHasReview() {
        return hasReview;
    }

    public void setHasReview(Boolean hasReview) {
        this.hasReview = hasReview;
    }
}
