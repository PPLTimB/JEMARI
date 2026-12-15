package com.jemari.revision.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO permintaan pengajuan revisi baru oleh UMKM (UC-14).
 */
public record CreateRevisionRequest(
        @NotBlank(message = "Catatan revisi wajib diisi")
        @Size(max = 1000, message = "Catatan revisi maksimal 1000 karakter")
        String notes
) {
}
