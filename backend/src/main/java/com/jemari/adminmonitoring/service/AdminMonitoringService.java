package com.jemari.adminmonitoring.service;

import com.jemari.adminmonitoring.dto.AdminMonitoringItemResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringPageResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringSummaryResponse;
import com.jemari.adminmonitoring.port.AdminMonitoringDataPort;
import com.jemari.common.exception.AppException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service untuk Pemantauan Admin Read-Only (PBI-29 / JRI-42).
 * Hanya read-only (tanpa {@code @Transactional} write).
 * Meneruskan pemanggilan ke {@link AdminMonitoringDataPort} dengan validasi
 * parameter paginasi sebelum delegasi.
 */
@Service
public class AdminMonitoringService {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 10;
    private static final int MIN_SIZE = 1;
    private static final int MAX_SIZE = 100;

    private final AdminMonitoringDataPort dataPort;

    public AdminMonitoringService(AdminMonitoringDataPort dataPort) {
        this.dataPort = dataPort;
    }

    public AdminMonitoringSummaryResponse getSummary() {
        return dataPort.getSummary();
    }

    public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getRequests(String status,
                                                                                String keyword,
                                                                                Integer page,
                                                                                Integer size) {
        int resolvedPage = resolvePage(page);
        int resolvedSize = resolveSize(size);
        validatePagination(resolvedPage, resolvedSize);
        return dataPort.getRequests(status, keyword, resolvedPage, resolvedSize);
    }

    public AdminMonitoringItemResponse getRequestById(Long id) {
        if (id == null) {
            throw new AppException("ID request tidak boleh kosong", HttpStatus.BAD_REQUEST);
        }
        return dataPort.getRequestById(id);
    }

    public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getProjects(String status,
                                                                                String keyword,
                                                                                Integer page,
                                                                                Integer size) {
        int resolvedPage = resolvePage(page);
        int resolvedSize = resolveSize(size);
        validatePagination(resolvedPage, resolvedSize);
        return dataPort.getProjects(status, keyword, resolvedPage, resolvedSize);
    }

    public AdminMonitoringItemResponse getProjectById(Long id) {
        if (id == null) {
            throw new AppException("ID project tidak boleh kosong", HttpStatus.BAD_REQUEST);
        }
        return dataPort.getProjectById(id);
    }

    public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getEscrows(String status,
                                                                               Integer page,
                                                                               Integer size) {
        int resolvedPage = resolvePage(page);
        int resolvedSize = resolveSize(size);
        validatePagination(resolvedPage, resolvedSize);
        return dataPort.getEscrows(status, resolvedPage, resolvedSize);
    }

    public AdminMonitoringItemResponse getEscrowById(Long id) {
        if (id == null) {
            throw new AppException("ID escrow tidak boleh kosong", HttpStatus.BAD_REQUEST);
        }
        return dataPort.getEscrowById(id);
    }

    /* ------------------------------------------------------------------ *
     *  Helper validasi paginasi                                          *
     * ------------------------------------------------------------------ */

    private int resolvePage(Integer page) {
        return page != null ? page : DEFAULT_PAGE;
    }

    private int resolveSize(Integer size) {
        return size != null ? size : DEFAULT_SIZE;
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new AppException("Parameter page harus >= 0", HttpStatus.BAD_REQUEST);
        }
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new AppException(
                    "Parameter size harus antara " + MIN_SIZE + " dan " + MAX_SIZE,
                    HttpStatus.BAD_REQUEST);
        }
    }
}
