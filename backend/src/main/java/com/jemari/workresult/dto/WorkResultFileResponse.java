
package com.jemari.workresult.dto;

import com.jemari.workresult.entity.WorkResultFile;
import com.jemari.workresult.entity.ApprovalStatus;

import java.time.LocalDateTime;

public class WorkResultFileResponse {

    private Long id;
    private String originalName;
    private String contentType;
    private Long fileSize;
    private LocalDateTime uploadedAt;
    private ApprovalStatus approvalStatus;

    public WorkResultFileResponse(
            Long id,
            String originalName,
            String contentType,
            Long fileSize,
            LocalDateTime uploadedAt,
            ApprovalStatus approvalStatus
    ) {
        this.id = id;
        this.originalName = originalName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.uploadedAt = uploadedAt;
        this.approvalStatus = approvalStatus;
    }

    public static WorkResultFileResponse fromEntity(
            WorkResultFile file
    ) {
        return new WorkResultFileResponse(
                file.getId(),
                file.getOriginalName(),
                file.getContentType(),
                file.getFileSize(),
                file.getUploadedAt(),
                file.getApprovalStatus()
        );
    }

    public Long getId() {
        return id;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getContentType() {
        return contentType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public ApprovalStatus getApprovalStatus() {
        return approvalStatus;
    }
}
