package com.jemari.revision.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO permintaan pembaruan catatan revisi oleh UMKM selama status masih SUBMITTED.
 */
public record UpdateRevisionRequest(
        @NotBlank(message = "Catatan revisi wajib diisi")
        @Size(max = 1000, message = "Catatan revisi maksimal 1000 karakter")
        String notes
) {
}
