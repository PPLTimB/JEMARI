package com.jemari.revision.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.common.exception.AppException;
import com.jemari.revision.dto.CreateRevisionRequest;
import com.jemari.revision.dto.RevisionRequestResponse;
import com.jemari.revision.dto.RevisionStatusResponse;
import com.jemari.revision.dto.UpdateRevisionRequest;
import com.jemari.revision.service.RevisionRequestService;
import com.jemari.user.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controller endpoint pengajuan dan pengelolaan permintaan revisi untuk role UMKM (PBI-15, UC-14).
 * Pemeriksaan role UMKM dilakukan langsung di controller ini tanpa mengubah SecurityConfig.
 */
@RestController
@RequestMapping("/api/umkm")
@PreAuthorize("hasRole('UMKM')")
public class RevisionRequestController {

    private final RevisionRequestService revisionRequestService;

    public RevisionRequestController(RevisionRequestService revisionRequestService) {
        this.revisionRequestService = revisionRequestService;
    }

    /**
     * Memeriksa apakah UMKM dapat mengajukan revisi pada pesanan tertentu beserta sisa kuotanya.
     */
    @GetMapping("/pesanan/{pesananId}/revisi/status")
    public ResponseEntity<ApiResponse<RevisionStatusResponse>> getRevisionStatus(
            @PathVariable Long pesananId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        RevisionStatusResponse response = revisionRequestService.getRevisionStatus(pesananId, umkmUserId);
        return ResponseEntity.ok(ApiResponse.ok("Status pengajuan revisi berhasil diambil", response));
    }

    /**
     * Mengajukan permintaan revisi baru terhadap pesanan milik UMKM.
     */
    @PostMapping("/pesanan/{pesananId}/revisi")
    public ResponseEntity<ApiResponse<RevisionRequestResponse>> createRevision(
            @PathVariable Long pesananId,
            @Valid @RequestBody CreateRevisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        RevisionRequestResponse response = revisionRequestService.createRevision(pesananId, umkmUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Permintaan revisi berhasil diajukan", response));
    }

    /**
     * Mengambil daftar permintaan revisi pada suatu pesanan milik UMKM.
     */
    @GetMapping("/pesanan/{pesananId}/revisi")
    public ResponseEntity<ApiResponse<List<RevisionRequestResponse>>> getRevisionsByOrder(
            @PathVariable Long pesananId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        List<RevisionRequestResponse> responses = revisionRequestService.getRevisionsByOrder(pesananId, umkmUserId);
        return ResponseEntity.ok(ApiResponse.ok("Daftar permintaan revisi berhasil diambil", responses));
    }

    /**
     * Mengambil detail satu permintaan revisi milik UMKM.
     */
    @GetMapping("/revisi/{id}")
    public ResponseEntity<ApiResponse<RevisionRequestResponse>> getRevisionById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        RevisionRequestResponse response = revisionRequestService.getRevisionById(id, umkmUserId);
        return ResponseEntity.ok(ApiResponse.ok("Detail permintaan revisi berhasil diambil", response));
    }

    /**
     * Memperbarui catatan perbaikan pada permintaan revisi yang masih berstatus SUBMITTED.
     */
    @PutMapping("/revisi/{id}")
    public ResponseEntity<ApiResponse<RevisionRequestResponse>> updateRevision(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRevisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        RevisionRequestResponse response = revisionRequestService.updateRevision(id, umkmUserId, request);
        return ResponseEntity.ok(ApiResponse.ok("Catatan permintaan revisi berhasil diperbarui", response));
    }

    /**
     * Menarik permintaan revisi dengan mengubah status menjadi WITHDRAWN.
     */
    @DeleteMapping("/revisi/{id}")
    public ResponseEntity<ApiResponse<RevisionRequestResponse>> withdrawRevision(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long umkmUserId = extractUmkmUserId(principal);
        RevisionRequestResponse response = revisionRequestService.withdrawRevision(id, umkmUserId);
        return ResponseEntity.ok(ApiResponse.ok("Permintaan revisi berhasil ditarik", response));
    }

    private Long extractUmkmUserId(UserPrincipal principal) {
        if (principal == null || principal.getId() == null) {
            throw new AppException("Pengguna tidak terautentikasi", HttpStatus.UNAUTHORIZED);
        }
        boolean isUmkm = principal.getAuthorities() != null
                && principal.getAuthorities().stream()
                        .anyMatch(authority -> "ROLE_UMKM".equals(authority.getAuthority()));
        if (!isUmkm) {
            throw new AppException(
                    "Hanya pengguna dengan peran UMKM yang dapat mengakses fitur revisi",
                    HttpStatus.FORBIDDEN
            );
        }
        return principal.getId();
    }
}
