
package com.jemari.application.dto;

import com.jemari.application.ApplicationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ApplicationResponse {

    private Long id;
    private Long requestId;
    private String requestTitle;
    private String coverLetter;
    private BigDecimal offeredPrice;
    private Integer estimatedDuration;
    private ApplicationStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ApplicationResponse() {
    }

    public ApplicationResponse(
            Long id,
            Long requestId,
            String requestTitle,
            String coverLetter,
            BigDecimal offeredPrice,
            Integer estimatedDuration,
            ApplicationStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.requestId = requestId;
        this.requestTitle = requestTitle;
        this.coverLetter = coverLetter;
        this.offeredPrice = offeredPrice;
        this.estimatedDuration = estimatedDuration;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getRequestId() {
        return requestId;
    }

    public String getRequestTitle() {
        return requestTitle;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public BigDecimal getOfferedPrice() {
        return offeredPrice;
    }

    public Integer getEstimatedDuration() {
        return estimatedDuration;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
