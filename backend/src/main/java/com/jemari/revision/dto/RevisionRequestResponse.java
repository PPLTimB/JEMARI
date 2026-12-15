package com.jemari.revision.dto;

import com.jemari.revision.entity.RevisionRequest;
import com.jemari.revision.entity.RevisionRequestStatus;

import java.time.LocalDateTime;

/**
 * DTO respons detail permintaan revisi.
 */
public record RevisionRequestResponse(
        Long id,
        Long orderId,
        Long requesterUserId,
        String notes,
        RevisionRequestStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime withdrawnAt
) {
    public static RevisionRequestResponse fromEntity(RevisionRequest entity) {
        return new RevisionRequestResponse(
                entity.getId(),
                entity.getOrderId(),
                entity.getRequesterUserId(),
                entity.getNotes(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getWithdrawnAt()
        );
    }
}
