package com.jemari.admin.user.controller;

import com.jemari.admin.user.dto.AdminUserDetailResponse;
import com.jemari.admin.user.dto.AdminUserPageResponse;
import com.jemari.admin.user.dto.CreateAdminUserRequest;
import com.jemari.admin.user.dto.UpdateUserStatusRequest;
import com.jemari.admin.user.service.AdminUserService;
import com.jemari.common.dto.ApiResponse;
import com.jemari.common.exception.AppException;
import com.jemari.user.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller pengelolaan akun pengguna oleh Admin (PBI-28, JRI-41, UC-25, FR-15).
 */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<AdminUserPageResponse>> listUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        requireAdmin(principal);
        AdminUserPageResponse response = adminUserService.listUsers(role, status, q, page, size);
        return ResponseEntity.ok(ApiResponse.ok("Daftar pengguna berhasil diambil", response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminUserDetailResponse>> getUserDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        requireAdmin(principal);
        AdminUserDetailResponse response = adminUserService.getUserDetail(id);
        return ResponseEntity.ok(ApiResponse.ok("Detail pengguna berhasil diambil", response));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AdminUserDetailResponse>> createUser(
            @Valid @RequestBody CreateAdminUserRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long adminUserId = requireAdmin(principal);
        AdminUserDetailResponse response = adminUserService.createUser(adminUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Akun pengguna berhasil dibuat", response));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<AdminUserDetailResponse>> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long adminUserId = requireAdmin(principal);
        AdminUserDetailResponse response = adminUserService.updateUserStatus(adminUserId, id, request);
        String message = response.active()
                ? "Akun pengguna berhasil diaktifkan"
                : "Akun pengguna berhasil dinonaktifkan";
        return ResponseEntity.ok(ApiResponse.ok(message, response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long adminUserId = requireAdmin(principal);
        adminUserService.deleteUser(adminUserId, id);
        return ResponseEntity.ok(ApiResponse.ok("Akun pengguna berhasil dihapus", null));
    }

    private Long requireAdmin(UserPrincipal principal) {
        if (principal == null) {
            throw new AppException("Autentikasi diperlukan", HttpStatus.UNAUTHORIZED);
        }
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!isAdmin) {
            throw new AppException("Anda tidak memiliki akses ke sumber daya ini", HttpStatus.FORBIDDEN);
        }
        return principal.getId();
    }
}
