package com.jemari.adminmonitoring.controller;

import com.jemari.adminmonitoring.dto.AdminMonitoringItemResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringPageResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringSummaryResponse;
import com.jemari.adminmonitoring.service.AdminMonitoringService;
import com.jemari.common.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Controller untuk Pemantauan Admin Read-Only (PBI-29 / JRI-42).
 * Base path: /api/admin/monitoring
 * Hanya method GET (read-only). Diakses hanya oleh ROLE ADMIN.
 *
 * <p>Endpoint yang tersedia:
 * <ul>
 *   <li>GET  /api/admin/monitoring/summary</li>
 *   <li>GET  /api/admin/monitoring/requests  (query: status?, keyword?, page=0, size=10)</li>
 *   <li>GET  /api/admin/monitoring/requests/{id}</li>
 *   <li>GET  /api/admin/monitoring/projects  (query: status?, keyword?, page=0, size=10)</li>
 *   <li>GET  /api/admin/monitoring/projects/{id}</li>
 *   <li>GET  /api/admin/monitoring/escrows   (query: status?, page=0, size=10)</li>
 *   <li>GET  /api/admin/monitoring/escrows/{id}</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/admin/monitoring")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMonitoringController {

    private final AdminMonitoringService adminMonitoringService;

    public AdminMonitoringController(AdminMonitoringService adminMonitoringService) {
        this.adminMonitoringService = adminMonitoringService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminMonitoringSummaryResponse>> getSummary() {
        AdminMonitoringSummaryResponse summary = adminMonitoringService.getSummary();
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.ok("Ringkasan pemantauan admin berhasil dimuat", summary));
    }

    @GetMapping("/requests")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminMonitoringPageResponse<AdminMonitoringItemResponse>>> getRequests(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> response =
                adminMonitoringService.getRequests(status, keyword, page, size);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.ok("Daftar request pemantauan admin berhasil dimuat", response));
    }

    @GetMapping("/requests/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminMonitoringItemResponse>> getRequestById(@PathVariable Long id) {
        AdminMonitoringItemResponse item = adminMonitoringService.getRequestById(id);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.ok("Detail request pemantauan admin berhasil dimuat", item));
    }

    @GetMapping("/projects")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminMonitoringPageResponse<AdminMonitoringItemResponse>>> getProjects(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> response =
                adminMonitoringService.getProjects(status, keyword, page, size);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.ok("Daftar project pemantauan admin berhasil dimuat", response));
    }

    @GetMapping("/projects/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminMonitoringItemResponse>> getProjectById(@PathVariable Long id) {
        AdminMonitoringItemResponse item = adminMonitoringService.getProjectById(id);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.ok("Detail project pemantauan admin berhasil dimuat", item));
    }

    @GetMapping({"/escrows", "/escrow-transactions"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminMonitoringPageResponse<AdminMonitoringItemResponse>>> getEscrows(
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> response =
                adminMonitoringService.getEscrows(status, page, size);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.ok("Daftar escrow pemantauan admin berhasil dimuat", response));
    }

    @GetMapping("/escrows/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminMonitoringItemResponse>> getEscrowById(@PathVariable Long id) {
        AdminMonitoringItemResponse item = adminMonitoringService.getEscrowById(id);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.ok("Detail escrow pemantauan admin berhasil dimuat", item));
    }
}
