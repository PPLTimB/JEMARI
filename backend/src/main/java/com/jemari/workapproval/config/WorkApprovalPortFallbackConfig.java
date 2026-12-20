package com.jemari.workapproval.config;

import com.jemari.workapproval.port.DeliverableApprovalPort;
import com.jemari.workapproval.port.NotifierPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;

/**
 * Konfigurasi fallback untuk port WorkApproval yang belum punya implementasi nyata.
 * Setiap @Bean memiliki @ConditionalOnMissingBean agar hanya satu implementasi yang aktif:
 * bila adapter nyata terdaftar, fallback otomatis tidak dipakai.
 *
 * <p>Fallback sengaja TIDAK melempar exception (tidak ada lagi 503):
 * - NotifierPort: no-op + log INFO (notifikasi adalah best-effort, tidak membatalkan approval).
 * - DeliverableApprovalPort: no-op + log WARN + TODO "minta Steven approveAllByProject".
 *
 * TODO JRI-37: ganti dengan adapter ke service asli setelah PBI-13/14/20/25 merge.
 */
@Configuration
public class WorkApprovalPortFallbackConfig {

    private static final Logger log = LoggerFactory.getLogger(WorkApprovalPortFallbackConfig.class);

    /**
     * Fallback NotifierPort: no-op dengan log INFO, tidak melempar exception.
     */
    @Bean
    @ConditionalOnMissingBean
    public NotifierPort notifierPortFallback() {
        return (userId, type, refId) -> log.info(
                "NotifierPort fallback: notifikasi dilewati (userId={}, type={}, refId={})",
                userId, type, refId);
    }

    /**
     * Fallback DeliverableApprovalPort: no-op dengan log WARN.
     * TODO: minta Steven approveAllByProject (adapter nyata ke WorkResultFileService).
     */
    @Bean
    @ConditionalOnMissingBean
    public DeliverableApprovalPort deliverableApprovalPortFallback() {
        return projectId -> log.warn(
                "DeliverableApprovalPort fallback: approveAll({}) tidak dilakukan. "
                        + "TODO: minta Steven approveAllByProject",
                projectId);
    }
}