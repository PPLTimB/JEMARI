package com.jemari.request.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.request.dto.SaveRequestDto;
import com.jemari.request.dto.SavedRequestResponse;
import com.jemari.request.dto.UpdateSavedRequestNoteDto;
import com.jemari.request.service.SavedRequestService;
import com.jemari.user.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/freelancer/saved-requests")
@PreAuthorize("hasRole('FREELANCER')")
public class SavedRequestController {

    private final SavedRequestService savedRequestService;

    public SavedRequestController(SavedRequestService savedRequestService) {
        this.savedRequestService = savedRequestService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SavedRequestResponse>> saveRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SaveRequestDto dto) {
        SavedRequestResponse response = savedRequestService.saveRequest(principal.getId(), dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Request berhasil disimpan", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SavedRequestResponse>>> getMySavedRequests(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<SavedRequestResponse> list = savedRequestService.getMySavedRequests(principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Daftar request tersimpan berhasil dimuat", list));
    }

    @RequestMapping(value = "/{savedId}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<ApiResponse<SavedRequestResponse>> updateNote(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long savedId,
            @Valid @RequestBody UpdateSavedRequestNoteDto dto) {
        SavedRequestResponse response = savedRequestService.updateNote(principal.getId(), savedId, dto);
        return ResponseEntity.ok(ApiResponse.ok("Catatan request tersimpan berhasil diperbarui", response));
    }

    @DeleteMapping("/{savedId}")
    public ResponseEntity<ApiResponse<Void>> deleteSavedRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long savedId) {
        savedRequestService.deleteSavedRequest(principal.getId(), savedId);
        return ResponseEntity.ok(ApiResponse.ok("Request berhasil dihapus dari daftar tersimpan", null));
    }
}
