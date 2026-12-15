package com.jemari.revision.gateway;

import com.jemari.common.exception.AppException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultGatewaysTest {

    private final DefaultOrderGateway orderGateway = new DefaultOrderGateway();
    private final DefaultRevisionQuotaGateway quotaGateway = new DefaultRevisionQuotaGateway();
    private final DefaultNotificationGateway notificationGateway = new DefaultNotificationGateway();

    @Test
    @DisplayName("DefaultOrderGateway menolak secara konservatif karena modul pesanan belum tersedia")
    void defaultOrderGateway_RejectsWithServiceUnavailable() {
        AppException getEx = assertThrows(AppException.class, () -> orderGateway.getOrder(1L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, getEx.getStatus());
        assertTrue(getEx.getMessage().contains("belum tersedia"));

        AppException markEx = assertThrows(AppException.class, () -> orderGateway.markOrderInRevision(1L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, markEx.getStatus());
    }

    @Test
    @DisplayName("DefaultRevisionQuotaGateway menolak secara konservatif karena modul kuota belum tersedia")
    void defaultQuotaGateway_RejectsWithServiceUnavailable() {
        AppException getEx = assertThrows(AppException.class, () -> quotaGateway.getRemainingQuota(1L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, getEx.getStatus());
        assertTrue(getEx.getMessage().contains("belum tersedia"));

        AppException consumeEx = assertThrows(AppException.class, () -> quotaGateway.consumeQuota(1L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, consumeEx.getStatus());

        AppException restoreEx = assertThrows(AppException.class, () -> quotaGateway.restoreQuota(1L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, restoreEx.getStatus());
    }

    @Test
    @DisplayName("DefaultNotificationGateway menolak secara konservatif karena modul notifikasi belum tersedia")
    void defaultNotificationGateway_RejectsWithServiceUnavailable() {
        AppException notifyEx = assertThrows(AppException.class,
                () -> notificationGateway.notifyRevisionSubmitted(2L, 1L, 10L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, notifyEx.getStatus());
        assertTrue(notifyEx.getMessage().contains("belum tersedia"));
    }

    @Test
    @DisplayName("OrderGateway.isAwaitingApproval mengenali variasi format status menunggu persetujuan")
    void isAwaitingApproval_RecognizesExpectedStatuses() {
        assertTrue(orderGateway.isAwaitingApproval("menunggu persetujuan"));
        assertTrue(orderGateway.isAwaitingApproval("MENUNGGU_PERSETUJUAN"));
        assertTrue(orderGateway.isAwaitingApproval("WAITING_APPROVAL"));
    }
}
