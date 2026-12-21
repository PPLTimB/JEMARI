package com.jemari.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO permintaan pembaruan rating bintang dan ulasan proyek oleh UMKM pemilik ulasan (UC-16).
 *
 * <p>// ASUMSI SEMENTARA: ubah ulasan boleh mengubah rating dan teks tanpa batas waktu,
 * dengan batas panjang teks 1000 karakter (menunggu konfirmasi PM).
 */
public record UpdateProjectReviewRequest(
        @NotNull(message = "Bintang harus dipilih")
        @Min(value = 1, message = "Bintang harus dipilih (1 sampai 5)")
        @Max(value = 5, message = "Bintang harus dipilih (1 sampai 5)")
        Integer rating,

        @NotBlank(message = "Ulasan harus diisi")
        @Size(max = 1000, message = "Ulasan maksimal 1000 karakter")
        String comment
) {
}
