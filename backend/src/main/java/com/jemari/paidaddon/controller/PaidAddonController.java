
package com.jemari.paidaddon.controller;

import com.jemari.paidaddon.dto.PaidAddonRequest;
import com.jemari.paidaddon.dto.PaidAddonResponse;
import com.jemari.paidaddon.service.PaidAddonService;
import com.jemari.user.User;
import com.jemari.user.UserRepository;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/paid-addons")
public class PaidAddonController {

    private final PaidAddonService paidAddonService;
    private final UserRepository userRepository;

    public PaidAddonController(
            PaidAddonService paidAddonService,
            UserRepository userRepository) {
        this.paidAddonService = paidAddonService;
        this.userRepository = userRepository;
    }

    private Long getCurrentFreelancerId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("Pengguna belum terautentikasi");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Pengguna tidak ditemukan"));

        if (!"FREELANCER".equals(user.getRole().name())) {
            throw new RuntimeException("Hanya FREELANCER yang dapat mengelola Paid Add-ons");
        }

        return user.getId();
    }

    @PostMapping
    public ResponseEntity<PaidAddonResponse> createAddon(
            Authentication authentication,
            @Valid @RequestBody PaidAddonRequest request) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paidAddonService.createAddon(freelancerId, request));
    }

    @GetMapping("/me")
    public ResponseEntity<List<PaidAddonResponse>> getMyAddons(
            Authentication authentication) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        return ResponseEntity.ok(paidAddonService.getMyAddons(freelancerId));
    }

    @GetMapping("/package/{packageId}")
    public ResponseEntity<List<PaidAddonResponse>> getActiveAddonsByPackage(
            @PathVariable Long packageId) {

        return ResponseEntity.ok(
                paidAddonService.getActiveAddonsByPackage(packageId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PaidAddonResponse> updateAddon(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody PaidAddonRequest request) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        return ResponseEntity.ok(
                paidAddonService.updateAddon(id, freelancerId, request));
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<PaidAddonResponse> toggleAddon(
            @PathVariable Long id,
            Authentication authentication) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        return ResponseEntity.ok(
                paidAddonService.toggleAddon(id, freelancerId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAddon(
            @PathVariable Long id,
            Authentication authentication) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        paidAddonService.deleteAddon(id, freelancerId);

        return ResponseEntity.noContent().build();
    }
}
