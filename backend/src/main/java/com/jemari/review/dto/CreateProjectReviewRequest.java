package com.jemari.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO permintaan pembuatan rating bintang dan ulasan proyek selesai oleh UMKM (UC-16).
 */
public record CreateProjectReviewRequest(
        @NotNull(message = "Bintang harus dipilih")
        @Min(value = 1, message = "Bintang harus dipilih (1 sampai 5)")
        @Max(value = 5, message = "Bintang harus dipilih (1 sampai 5)")
        Integer rating,

        // ASUMSI SEMENTARA: batas panjang ulasan 1000 karakter (menunggu konfirmasi PM).
        @NotBlank(message = "Ulasan harus diisi")
        @Size(max = 1000, message = "Ulasan maksimal 1000 karakter")
        String comment
) {
}
