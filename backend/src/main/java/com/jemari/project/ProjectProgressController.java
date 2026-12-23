package com.jemari.project;

import com.jemari.common.dto.ApiResponse;
import com.jemari.project.dto.CreateProgressNoteRequest;
import com.jemari.project.dto.ProgressNoteResponse;
import com.jemari.project.dto.UpdateProgressNoteRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/progress")
public class ProjectProgressController {

    private final ProjectProgressService projectProgressService;

    public ProjectProgressController(ProjectProgressService projectProgressService) {
        this.projectProgressService = projectProgressService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FREELANCER', 'UMKM')")
    public ResponseEntity<ApiResponse<List<ProgressNoteResponse>>> getProgressNotes(
            @PathVariable Long projectId,
            Authentication authentication) {
        List<ProgressNoteResponse> notes = projectProgressService.getProgressNotes(
                authentication.getName(), projectId
        );
        return ResponseEntity.ok(ApiResponse.ok("Daftar catatan progres berhasil diambil", notes));
    }

    @GetMapping("/{noteId}")
    @PreAuthorize("hasAnyRole('FREELANCER', 'UMKM')")
    public ResponseEntity<ApiResponse<ProgressNoteResponse>> getProgressNoteById(
            @PathVariable Long projectId,
            @PathVariable Long noteId,
            Authentication authentication) {
        ProgressNoteResponse note = projectProgressService.getProgressNoteById(
                authentication.getName(), projectId, noteId
        );
        return ResponseEntity.ok(ApiResponse.ok("Detail catatan progres berhasil diambil", note));
    }

    @PostMapping
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<ProgressNoteResponse>> createProgressNote(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateProgressNoteRequest request,
            Authentication authentication) {
        ProgressNoteResponse created = projectProgressService.createProgressNote(
                authentication.getName(), projectId, request
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Catatan progres berhasil ditambahkan", created));
    }

    @PutMapping("/{noteId}")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<ProgressNoteResponse>> updateProgressNote(
            @PathVariable Long projectId,
            @PathVariable Long noteId,
            @Valid @RequestBody UpdateProgressNoteRequest request,
            Authentication authentication) {
        ProgressNoteResponse updated = projectProgressService.updateProgressNote(
                authentication.getName(), projectId, noteId, request
        );
        return ResponseEntity.ok(ApiResponse.ok("Catatan progres berhasil diperbarui", updated));
    }

    @DeleteMapping("/{noteId}")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<Void>> deleteProgressNote(
            @PathVariable Long projectId,
            @PathVariable Long noteId,
            Authentication authentication) {
        projectProgressService.deleteProgressNote(
                authentication.getName(), projectId, noteId
        );
        return ResponseEntity.ok(ApiResponse.ok("Catatan progres berhasil dihapus", null));
    }
}
