package com.jemari.adminmonitoring.config;

import com.jemari.adminmonitoring.dto.AdminMonitoringItemResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringPageResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringSummaryResponse;
import com.jemari.adminmonitoring.port.AdminMonitoringDataPort;
import com.jemari.common.exception.AppException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

/**
 * Konfigurasi fallback untuk {@link AdminMonitoringDataPort} yang belum punya
 * implementasi nyata. Setiap {@code @Bean} memiliki
 * {@code @ConditionalOnMissingBean} agar hanya satu implementasi yang aktif:
 * bila adapter nyata terdaftar, fallback otomatis tidak dipakai.
 *
 * <p>Fallback sengaja melempar {@link AppException} dengan HTTP
 * 503 SERVICE_UNAVAILABLE agar endpoint menyampaikan bahwa modul terkait belum
 * terhubung ke query lintas-user modul rekan (request/, project/, escrow/),
 * daripada gagal diam-diam.
 */
@Configuration
public class AdminMonitoringPortFallbackConfig {

    @Bean
    @ConditionalOnMissingBean
    public AdminMonitoringDataPort adminMonitoringDataPortFallback() {
        return new AdminMonitoringDataPort() {

            @Override
            public AdminMonitoringSummaryResponse getSummary() {
                throw new AppException(
                        "Fitur pemantauan admin belum terhubung ke modul rekan: "
                                + "AdminMonitoringDataPort.getSummary belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            @Override
            public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getRequests(String status,
                                                                                        String keyword,
                                                                                        int page, int size) {
                throw new AppException(
                        "Fitur pemantauan admin belum terhubung ke modul request: "
                                + "AdminMonitoringDataPort.getRequests belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            @Override
            public AdminMonitoringItemResponse getRequestById(Long id) {
                throw new AppException(
                        "Fitur pemantauan admin belum terhubung ke modul request: "
                                + "AdminMonitoringDataPort.getRequestById belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            @Override
            public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getProjects(String status,
                                                                                        String keyword,
                                                                                        int page, int size) {
                throw new AppException(
                        "Fitur pemantauan admin belum terhubung ke modul project: "
                                + "AdminMonitoringDataPort.getProjects belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            @Override
            public AdminMonitoringItemResponse getProjectById(Long id) {
                throw new AppException(
                        "Fitur pemantauan admin belum terhubung ke modul project: "
                                + "AdminMonitoringDataPort.getProjectById belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            @Override
            public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getEscrows(String status,
                                                                                       int page, int size) {
                throw new AppException(
                        "Fitur pemantauan admin belum terhubung ke modul escrow: "
                                + "AdminMonitoringDataPort.getEscrows belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            @Override
            public AdminMonitoringItemResponse getEscrowById(Long id) {
                throw new AppException(
                        "Fitur pemantauan admin belum terhubung ke modul escrow: "
                                + "AdminMonitoringDataPort.getEscrowById belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }
        };
    }
}
