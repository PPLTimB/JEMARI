package com.jemari.admin.user.dto;

import com.jemari.umkm.BusinessScale;
import com.jemari.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload penambahan akun pengguna (UMKM atau FREELANCER) oleh Admin.
 *
 * <p>Validasi dasar email dan password mengikuti {@code RegisterRequest}. Field profil wajib
 * diperiksa secara kondisional sesuai peran di {@code AdminUserService}:
 * <ul>
 *     <li>UMKM: {@code businessName}, {@code category}, {@code businessScale} wajib diisi (tanpa nilai default karangan).</li>
 *     <li>FREELANCER: {@code fullName} dan {@code phoneNumber} wajib diisi (mengikuti {@code FreelancerProfileRequest}).</li>
 * </ul>
 */
public record CreateAdminUserRequest(
        @NotBlank(message = "Email wajib diisi")
        @Email(message = "Format email tidak valid")
        @Size(max = 255, message = "Email maksimal 255 karakter")
        String email,

        @NotBlank(message = "Password wajib diisi")
        @Size(min = 8, message = "Password minimal 8 karakter")
        String password,

        @NotNull(message = "Peran wajib dipilih")
        Role role,

        // Field profil UMKM (mengikuti RegisterRequest)
        @Size(max = 150, message = "Nama usaha maksimal 150 karakter")
        String businessName,

        @Size(max = 100, message = "Kategori usaha maksimal 100 karakter")
        String category,

        BusinessScale businessScale,

        String description,

        @Size(max = 20, message = "Nomor telepon maksimal 20 karakter")
        String phoneNumber,

        @Email(message = "Format email kontak tidak valid")
        @Size(max = 255, message = "Email kontak maksimal 255 karakter")
        String contactEmail,

        // Field profil Freelancer (mengikuti FreelancerProfileRequest & batas kolom SQL V1)
        @Size(max = 100, message = "Nama lengkap maksimal 100 karakter")
        String fullName,

        @Size(max = 2000, message = "Bio maksimal 2000 karakter")
        String bio,

        @Size(max = 150, message = "Headline maksimal 150 karakter")
        String headline,

        @Size(max = 100, message = "Nama kota maksimal 100 karakter")
        String city,

        @Size(max = 100, message = "Nama provinsi maksimal 100 karakter")
        String province,

        @Size(max = 255, message = "URL avatar maksimal 255 karakter")
        String avatarUrl,

        @Size(max = 1000, message = "Alasan maksimal 1000 karakter")
        String reason
) {
}
