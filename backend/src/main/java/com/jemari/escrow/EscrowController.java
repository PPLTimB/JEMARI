package com.jemari.escrow;

import com.jemari.common.dto.ApiResponse;
import com.jemari.escrow.dto.EscrowRequest;
import com.jemari.escrow.dto.EscrowResponse;
import com.jemari.project.Project;
import com.jemari.project.ProjectService;
import com.jemari.umkm.UmkmProfile;
import com.jemari.umkm.UmkmProfileRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RestController
@RequestMapping("/api/escrows")
public class EscrowController {

    private final EscrowService escrowService;
    private final ProjectService projectService;
    private final UmkmProfileRepository umkmProfileRepository;

    public EscrowController(EscrowService escrowService,
                             ProjectService projectService,
                             UmkmProfileRepository umkmProfileRepository) {
        this.escrowService = escrowService;
        this.projectService = projectService;
        this.umkmProfileRepository = umkmProfileRepository;
    }

    @PostMapping
        @Transactional
    public ResponseEntity<ApiResponse<EscrowResponse>> payDp(
            @Valid @RequestBody EscrowRequest request,
            Authentication authentication) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);
        Project project = projectService.getById(request.getProjectId());
        validateProjectOwnership(project, umkmProfile);

        EscrowTransaction created = escrowService.payDp(project);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("DP berhasil dibayar, dana ditahan di escrow", EscrowResponse.fromEntity(created)));
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<EscrowResponse>>> getMyEscrows(Authentication authentication) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);
        List<EscrowResponse> escrows = escrowService.getByUmkmProfileId(umkmProfile.getId())
                .stream()
                .map(EscrowResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(ApiResponse.ok("Daftar escrow berhasil diambil", escrows));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<EscrowResponse>> getEscrowById(
            @PathVariable Long id,
            Authentication authentication) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);
        EscrowTransaction escrow = escrowService.getById(id);
        validateEscrowOwnership(escrow, umkmProfile);

        return ResponseEntity.ok(ApiResponse.ok("Detail escrow berhasil diambil", EscrowResponse.fromEntity(escrow)));
    }

    @PatchMapping("/{id}/cancel")
    @Transactional
    public ResponseEntity<ApiResponse<EscrowResponse>> cancelEscrow(
            @PathVariable Long id,
            Authentication authentication) {
        UmkmProfile umkmProfile = getCurrentUmkmProfile(authentication);
        EscrowTransaction escrow = escrowService.getById(id);
        validateEscrowOwnership(escrow, umkmProfile);

        EscrowTransaction cancelled = escrowService.cancel(id);
        return ResponseEntity.ok(ApiResponse.ok("DP berhasil dibatalkan", EscrowResponse.fromEntity(cancelled)));
    }

    private UmkmProfile getCurrentUmkmProfile(Authentication authentication) {
        String email = authentication.getName();
        return umkmProfileRepository.findByUserEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Hanya akun UMKM yang dapat mengakses fitur ini"));
    }

    private void validateProjectOwnership(Project project, UmkmProfile umkmProfile) {
        if (!project.getUmkmProfile().getId().equals(umkmProfile.getId())) {
            throw new AccessDeniedException("Anda tidak memiliki akses ke project ini");
        }
    }

    private void validateEscrowOwnership(EscrowTransaction escrow, UmkmProfile umkmProfile) {
        if (!escrow.getProject().getUmkmProfile().getId().equals(umkmProfile.getId())) {
            throw new AccessDeniedException("Anda tidak memiliki akses ke escrow ini");
        }
    }
}