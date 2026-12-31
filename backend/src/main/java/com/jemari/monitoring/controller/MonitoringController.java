package com.jemari.monitoring.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.monitoring.dto.MonitoringListResponse;
import com.jemari.monitoring.dto.MonitoringSummaryResponse;
import com.jemari.monitoring.service.MonitoringService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/monitoring")
@PreAuthorize("hasRole('UMKM')")
public class MonitoringController {

    private final MonitoringService monitoringService;

    public MonitoringController(MonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<MonitoringSummaryResponse>> getSummary(Principal principal) {
        MonitoringSummaryResponse summary = monitoringService.getSummary(principal.getName());
        return ResponseEntity.ok(ApiResponse.ok("Ringkasan pemantauan berhasil dimuat", summary));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<MonitoringListResponse>> getMonitoringItems(
            Principal principal,
            @RequestParam(required = false, defaultValue = "ALL") String type,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "updated_desc") String sort) {
        MonitoringListResponse response = monitoringService.getMonitoringItems(
                principal.getName(),
                type,
                status,
                search,
                sort
        );
        return ResponseEntity.ok(ApiResponse.ok("Daftar pemantauan berhasil dimuat", response));
    }
}
