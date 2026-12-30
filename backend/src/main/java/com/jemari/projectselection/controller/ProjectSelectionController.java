package com.jemari.projectselection.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.projectselection.dto.SelectApplicantRequest;
import com.jemari.projectselection.dto.SelectApplicantResponse;
import com.jemari.projectselection.service.ProjectSelectionService;
import com.jemari.user.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Controller untuk pemilihan pelamar dan pembuatan proyek (PBI-23 / JRI-36 Tahap 2).
 * Base path: /api/project-selections
 *
 * <p>POST  /api/project-selections  -> hanya UMKM (@PreAuthorize hasRole('UMKM'));
 *      userId diambil dari @AuthenticationPrincipal UserPrincipal.
 */
@RestController
@RequestMapping("/api/project-selections")
public class ProjectSelectionController {

    private final ProjectSelectionService projectSelectionService;

    public ProjectSelectionController(ProjectSelectionService projectSelectionService) {
        this.projectSelectionService = projectSelectionService;
    }

    /**
     * POST /api/project-selections
     * Body: { "applicationId": 123, "notes": "Catatan opsional" }
     * Hanya UMKM yang boleh memanggil endpoint ini. Memicu alur pemilihan pelamar
     * dan pembuatan proyek di ProjectSelectionService (satu transaksi).
     */
    @PostMapping
    @PreAuthorize("hasRole('UMKM')")
    public ResponseEntity<ApiResponse<SelectApplicantResponse>> selectApplicant(
            @Valid @RequestBody SelectApplicantRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {

        SelectApplicantResponse response = projectSelectionService.selectApplicant(
                principal.getId(), req);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Pelamar berhasil dipilih dan proyek dibuat", response));
    }
}