package com.jemari.admin.user.dto;

import com.jemari.umkm.BusinessScale;

import java.time.LocalDateTime;
import java.util.List;

public record AdminUserDetailResponse(
        Long id,
        String email,
        String name,
        String role,
        String status,
        boolean active,
        long totalProjects,
        long activeProjects,
        UmkmProfileInfo umkmProfile,
        FreelancerProfileInfo freelancerProfile,
        List<UserStatusLogResponse> statusLogs,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public record UmkmProfileInfo(
            Long id,
            String businessName,
            String category,
            BusinessScale businessScale,
            String description,
            String phoneNumber,
            String contactEmail,
            String logoUrl,
            boolean active
    ) {
    }

    public record FreelancerProfileInfo(
            Long id,
            String fullName,
            String phoneNumber,
            String bio,
            String headline,
            String city,
            String province,
            String avatarUrl
    ) {
    }
}
