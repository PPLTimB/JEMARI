
package com.jemari.application;

import com.jemari.application.dto.ApplicationResponse;
import com.jemari.application.dto.CreateApplicationDto;
import com.jemari.application.dto.UpdateApplicationDto;
import com.jemari.common.dto.ApiResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> createApplication(
            @Valid @RequestBody CreateApplicationDto dto,
            Principal principal) {

        ApplicationResponse response =
                applicationService.createApplication(dto, principal.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Lamaran berhasil dikirim", response));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> getMyApplications(
            Principal principal) {

        List<ApplicationResponse> list =
                applicationService.getMyApplications(principal.getName());

        return ResponseEntity.ok(
                ApiResponse.ok("Daftar lamaran berhasil dimuat", list));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> getApplicationById(
            @PathVariable Long id,
            Principal principal) {

        ApplicationResponse response =
                applicationService.getApplicationById(id, principal.getName());

        return ResponseEntity.ok(
                ApiResponse.ok("Detail lamaran berhasil dimuat", response));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateApplication(
            @PathVariable Long id,
            @Valid @RequestBody UpdateApplicationDto dto,
            Principal principal) {

        ApplicationResponse response =
                applicationService.updateApplication(id, dto, principal.getName());

        return ResponseEntity.ok(
                ApiResponse.ok("Lamaran berhasil diperbarui", response));
    }

    @PatchMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<Void>> withdrawApplication(
            @PathVariable Long id,
            Principal principal) {

        applicationService.withdrawApplication(id, principal.getName());

        return ResponseEntity.ok(
                ApiResponse.ok("Lamaran berhasil ditarik", null));
    }
}
