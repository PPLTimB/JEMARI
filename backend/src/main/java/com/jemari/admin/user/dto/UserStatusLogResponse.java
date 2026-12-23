package com.jemari.admin.user.dto;

import com.jemari.admin.user.entity.UserStatusLog;

import java.time.LocalDateTime;

public record UserStatusLogResponse(
        Long id,
        Long adminUserId,
        Long targetUserId,
        String targetEmail,
        String targetRole,
        String action,
        String oldStatus,
        String newStatus,
        String reason,
        LocalDateTime createdAt
) {
    public static UserStatusLogResponse fromEntity(UserStatusLog log) {
        return new UserStatusLogResponse(
                log.getId(),
                log.getAdminUserId(),
                log.getTargetUserId(),
                log.getTargetEmail(),
                log.getTargetRole(),
                log.getAction() != null ? log.getAction().name() : null,
                log.getOldStatus(),
                log.getNewStatus(),
                log.getReason(),
                log.getCreatedAt()
        );
    }
}
