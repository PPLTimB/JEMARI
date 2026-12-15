package com.jemari.request.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.request.RequestService;
import com.jemari.request.dto.RequestResponse;
import com.jemari.user.UserPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/freelancer/requests")
@PreAuthorize("hasRole('FREELANCER')")
public class FreelancerRequestController {

    private final RequestService requestService;

    public FreelancerRequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<RequestResponse>>> getOpenRequests(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal budgetMin,
            @RequestParam(required = false) BigDecimal budgetMax,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long viewerUserId = principal != null ? principal.getId() : null;
        List<RequestResponse> list = requestService.searchOpenRequests(
                keyword, category, budgetMin, budgetMax, sort, viewerUserId
        );
        return ResponseEntity.ok(ApiResponse.ok("Daftar request terbuka berhasil dimuat", list));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RequestResponse>> getOpenRequestDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long viewerUserId = principal != null ? principal.getId() : null;
        RequestResponse response = requestService.getRequestDetailForFreelancer(id, viewerUserId);
        return ResponseEntity.ok(ApiResponse.ok("Detail request berhasil dimuat", response));
    }
}
