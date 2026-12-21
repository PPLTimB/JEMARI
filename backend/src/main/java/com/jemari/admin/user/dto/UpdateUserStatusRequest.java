package com.jemari.admin.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload aktivasi atau penonaktifan akun pengguna oleh Admin (UC-25).
 *
 * <p>Nilai {@code status} yang diperbolehkan: {@code ACTIVE} atau {@code INACTIVE}.
 */
public record UpdateUserStatusRequest(
        @NotBlank(message = "Status akun wajib diisi")
        String status,

        @Size(max = 1000, message = "Alasan maksimal 1000 karakter")
        String reason
) {
}
