package com.jemari.adminmonitoring.port;

import com.jemari.adminmonitoring.dto.AdminMonitoringItemResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringPageResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringSummaryResponse;

/**
 * Port data untuk Pemantauan Admin Read-Only (PBI-29 / JRI-42).
 * Implementasi nyata akan dihubungkan ke query lintas-user modul rekan
 * (request/, project/, escrow/) setelah desain bersama selesai.
 * Selama belum ada adapter, fallback config menyediakan implementasi yang
 * melempar AppException (HTTP 503 SERVICE_UNAVAILABLE).
 */
public interface AdminMonitoringDataPort {

    AdminMonitoringSummaryResponse getSummary();

    AdminMonitoringPageResponse<AdminMonitoringItemResponse> getRequests(String status, String keyword,
                                                                         int page, int size);

    AdminMonitoringItemResponse getRequestById(Long id);

    AdminMonitoringPageResponse<AdminMonitoringItemResponse> getProjects(String status, String keyword,
                                                                         int page, int size);

    AdminMonitoringItemResponse getProjectById(Long id);

    AdminMonitoringPageResponse<AdminMonitoringItemResponse> getEscrows(String status, int page, int size);

    AdminMonitoringItemResponse getEscrowById(Long id);
}
