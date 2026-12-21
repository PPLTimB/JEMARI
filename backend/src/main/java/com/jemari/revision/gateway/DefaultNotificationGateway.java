package com.jemari.revision.gateway;

import com.jemari.common.exception.AppException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Implementasi sementara {@link NotificationGateway} karena {@code NotificationService}
 * (milik Clavin, PBI-25) belum tersedia di branch ini.
 *
 * <p>Bagian yang menunggu kesepakatan dengan Clavin:
 * <ul>
 *     <li>Package dan nama class {@code NotificationService}.</li>
 *     <li>Nama method, parameter (mis. userId penerima, tipe/event notifikasi, pesan, referensi orderId/revisionId), dan nilai kembaliannya.</li>
 * </ul>
 */
@Component("pbi15NotificationGateway")
public class DefaultNotificationGateway implements NotificationGateway {

    private static final String MODULE_UNAVAILABLE_MESSAGE =
            "Modul notifikasi belum tersedia pada branch ini";

    @Override
    public void notifyRevisionSubmitted(Long freelancerUserId, Long orderId, Long revisionRequestId) {
        // TODO: Sambungkan ke NotificationService milik Clavin setelah tersedia di develop.
        throw new AppException(MODULE_UNAVAILABLE_MESSAGE, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
