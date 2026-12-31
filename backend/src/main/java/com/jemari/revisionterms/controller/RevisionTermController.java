package com.jemari.revisionterms.controller;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.revisionterms.dto.RevisionTermRequest;
import com.jemari.revisionterms.dto.RevisionTermResponse;
import com.jemari.revisionterms.service.RevisionTermService;
import com.jemari.user.User;
import com.jemari.user.UserRepository;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/revision-terms")
public class RevisionTermController {

    private final RevisionTermService revisionTermService;
    private final UserRepository userRepository;

    public RevisionTermController(
            RevisionTermService revisionTermService,
            UserRepository userRepository) {
        this.revisionTermService = revisionTermService;
        this.userRepository = userRepository;
    }

    private Long getCurrentFreelancerId(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AppException(
                    "Pengguna belum terautentikasi",
                    HttpStatus.UNAUTHORIZED
            );
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pengguna tidak ditemukan"));

        if (!"FREELANCER".equals(user.getRole().name())) {
            throw new AppException(
                    "Hanya FREELANCER yang dapat mengelola ketentuan revisi",
                    HttpStatus.FORBIDDEN
            );
        }

        return user.getId();
    }

    // CREATE
    @PostMapping
    public ResponseEntity<RevisionTermResponse> createTerm(
            Authentication authentication,
            @Valid @RequestBody RevisionTermRequest request) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        var term = revisionTermService.createTerm(
                freelancerId,
                request.getServicePackageId(),
                request.getRevisionQuota(),
                request.getRevisionDeadlineDays()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RevisionTermResponse.fromEntity(term));
    }

    // READ
    @GetMapping("/me")
    public ResponseEntity<List<RevisionTermResponse>> getMyTerms(
            Authentication authentication) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        List<RevisionTermResponse> responses =
                revisionTermService.getMyTerms(freelancerId)
                        .stream()
                        .map(RevisionTermResponse::fromEntity)
                        .toList();

        return ResponseEntity.ok(responses);
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<RevisionTermResponse> updateTerm(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody RevisionTermRequest request) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        var term = revisionTermService.updateTerm(
                id,
                freelancerId,
                request.getRevisionQuota(),
                request.getRevisionDeadlineDays()
        );

        return ResponseEntity.ok(RevisionTermResponse.fromEntity(term));
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTerm(
            @PathVariable Long id,
            Authentication authentication) {

        Long freelancerId = getCurrentFreelancerId(authentication);

        revisionTermService.deleteTerm(id, freelancerId);

        return ResponseEntity.noContent().build();
    }
}