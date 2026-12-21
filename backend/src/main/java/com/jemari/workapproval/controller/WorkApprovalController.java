package com.jemari.workapproval.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.user.UserPrincipal;
import com.jemari.workapproval.dto.CreateWorkApprovalRequest;
import com.jemari.workapproval.dto.WorkApprovalResponse;
import com.jemari.workapproval.port.WorkApprovalPort;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Controller work approval (PBI-24 / JRI-37 Tahap 2).
 * Base path: /api/work-approvals
 *
 * <p>POST  /api/work-approvals                     -> hanya UMKM (@PreAuthorize hasRole('UMKM'));
 *      userId diambil dari @AuthenticationPrincipal UserPrincipal.
 * GET   /api/work-approvals/project/{projectId}    -> validasi akses (pemilik UMKM / freelancer proyek /
 *      ADMIN) dilakukan di WorkApprovalService.getByProjectId(projectId, userId, isAdmin);
 *      tidak ada @PreAuthorize SpEL yang membandingkan username dengan projectId.
 * Endpoint GET ini otentikasi lepas SecurityConfig (anyRequest().authenticated()).
 */
@RestController
@RequestMapping("/api/work-approvals")
public class WorkApprovalController {

    private final WorkApprovalPort workApprovalPort;

    public WorkApprovalController(WorkApprovalPort workApprovalPort) {
        this.workApprovalPort = workApprovalPort;
    }

    /**
     * POST /api/work-approvals
     * Body: { "projectId": 123, "note": "Catatan opsional" }
     * Hanya UMKM yang boleh memanggil endpoint ini; memicu alur persetujuan di
     * WorkApprovalService.approve (satu transaksi: simpan approval -> approve deliverable
     * -> releaseSecondPayment -> notify freelancer).
     */
    @PostMapping
    @PreAuthorize("hasRole('UMKM')")
    public ResponseEntity<ApiResponse<WorkApprovalResponse>> approve(
            @Valid @RequestBody CreateWorkApprovalRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        WorkApprovalResponse response = workApprovalPort.approve(
                request.getProjectId(),
                principal.getId(),
                request.getNote());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Persetujuan work approval berhasil", response));
    }

    /**
     * GET /api/work-approvals/project/{projectId}
     * Bisa dibaca oleh: UMKM pemilik proyek, freelancer proyek, dan ADMIN.
     * Validasi akses di service; isAdmin ditentukan dari authority ROLE_ADMIN principal.
     */
    @GetMapping("/project/{projectId}")
    public ResponseEntity<ApiResponse<WorkApprovalResponse>> getByProjectId(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserPrincipal principal) {

        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));

        WorkApprovalResponse response = workApprovalPort.getByProjectId(
                projectId,
                principal.getId(),
                isAdmin);

        return ResponseEntity
                .ok(ApiResponse.ok("Detail work approval berhasil dimuat", response));
    }
}