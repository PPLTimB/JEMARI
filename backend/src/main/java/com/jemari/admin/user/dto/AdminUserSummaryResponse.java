package com.jemari.admin.user.dto;

import java.time.LocalDateTime;

public record AdminUserSummaryResponse(
        Long id,
        String email,
        String name,
        String role,
        String status,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
