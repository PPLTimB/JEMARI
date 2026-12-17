package com.jemari.application;

import com.jemari.application.dto.ApplicantResponse;
import com.jemari.application.dto.ShortlistResponse;
import com.jemari.application.dto.UpdateShortlistNotesDto;
import com.jemari.common.dto.ApiResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/shortlists")
@PreAuthorize("hasRole('UMKM')")
public class ShortlistController {

    private final ShortlistService shortlistService;

    public ShortlistController(ShortlistService shortlistService) {
        this.shortlistService = shortlistService;
    }

    @GetMapping("/applicants")
    public ResponseEntity<ApiResponse<List<ApplicantResponse>>> getApplicantsByRequest(
        @RequestParam Long requestId,
        Principal principal) {

        List<ApplicantResponse> applicants =
            shortlistService.getApplicantsByRequest(
                    principal.getName(), requestId);

        return ResponseEntity.ok(
            ApiResponse.ok("Daftar pelamar berhasil dimuat", applicants));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ShortlistResponse>> addToShortlist(
            @RequestParam Long applicationId,
            Principal principal) {

        ShortlistResponse shortlist = shortlistService.addToShortlist(
                principal.getName(), applicationId);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.ok("Kandidat berhasil ditambahkan ke shortlist", shortlist));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ShortlistResponse>>> getMyShortlists(
            Principal principal) {

        List<ShortlistResponse> shortlists =
                shortlistService.getMyShortlists(principal.getName());

        return ResponseEntity.ok(
                ApiResponse.ok("Daftar shortlist berhasil dimuat", shortlists));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShortlistResponse>> getShortlistById(
            @PathVariable Long id,
            Principal principal) {

        ShortlistResponse shortlist =
                shortlistService.getShortlistById(principal.getName(), id);

        return ResponseEntity.ok(
                ApiResponse.ok("Detail shortlist berhasil dimuat", shortlist));
    }

    @PutMapping("/{id}/notes")
    public ResponseEntity<ApiResponse<ShortlistResponse>> updateShortlistNotes(
            @PathVariable Long id,
            @Valid @RequestBody UpdateShortlistNotesDto request,
            Principal principal) {

        ShortlistResponse shortlist = shortlistService.updateShortlistNotes(
                principal.getName(), id, request.getNotes());

        return ResponseEntity.ok(
                ApiResponse.ok("Catatan shortlist berhasil diperbarui", shortlist));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> removeFromShortlist(
            @PathVariable Long id,
            Principal principal) {

        shortlistService.removeFromShortlist(principal.getName(), id);

        return ResponseEntity.ok(
                ApiResponse.ok("Kandidat berhasil dihapus dari shortlist", null));
    }
}
