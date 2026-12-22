package com.jemari.projectselection.config;

import com.jemari.common.exception.AppException;
import com.jemari.projectselection.port.ApplicationSelectionPort;
import com.jemari.projectselection.port.ApplicationSnapshot;
import com.jemari.projectselection.port.ProjectCreationPort;
import com.jemari.projectselection.port.RequestSnapshot;
import com.jemari.projectselection.port.RequestStatusPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

/**
 * Konfigurasi fallback untuk port-projectselection yang belum punya implementasi nyata.
 * Setiap @Bean memiliki @ConditionalOnMissingBean agar hanya satu implementasi yang aktif:
 * bila adapter nyata terdaftar, fallback otomatis tidak dipakai.
 *
 * <p>Fallback sengaja melempar AppException dengan HTTP 503 SERVICE_UNAVAILABLE agar
 * endpoint menyampaikan bahwa modul terkait belum siap, daripada gagal diam-diam.
 */
@Configuration
public class ProjectSelectionPortFallbackConfig {

    @Bean
    @ConditionalOnMissingBean
    public ApplicationSelectionPort applicationSelectionPortFallback() {
        return new ApplicationSelectionPort() {
            @Override
            public ApplicationSnapshot findById(Long applicationId) {
                throw new AppException(
                        "Fitur pemilihan pelamar belum terhubung ke modul application: "
                                + "ApplicationSelectionPort.findById belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            @Override
            public void acceptAndRejectOthers(Long requestId, Long acceptedApplicationId) {
                throw new AppException(
                        "Fitur pemilihan pelamar belum terhubung ke modul application: "
                                + "ApplicationSelectionPort.acceptAndRejectOthers belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean
    public RequestStatusPort requestStatusPortFallback() {
        return new RequestStatusPort() {
            @Override
            public RequestSnapshot findById(Long requestId) {
                throw new AppException(
                        "Fitur pemilihan pelamar belum terhubung ke modul request: "
                                + "RequestStatusPort.findById belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            @Override
            public void markInProgress(Long requestId) {
                throw new AppException(
                        "Fitur pemilihan pelamar belum terhubung ke modul request: "
                                + "RequestStatusPort.markInProgress belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean
    public ProjectCreationPort projectCreationPortFallback() {
        return new ProjectCreationPort() {
            @Override
            public Long createFromApplication(Long applicationId, String notes) {
                throw new AppException(
                        "Fitur pemilihan pelamar belum terhubung ke modul project: "
                                + "ProjectCreationPort.createFromApplication belum diimplementasi.",
                        HttpStatus.SERVICE_UNAVAILABLE);
            }
        };
    }
}