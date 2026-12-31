package com.jemari.revision.gateway;

import com.jemari.common.exception.AppException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Implementasi sementara {@link RevisionQuotaGateway} karena modul kuota revisi
 * (milik Steven, PBI-07/PBI-08) belum tersedia di branch ini.
 *
 * <p>Bagian yang menunggu kesepakatan dengan Steven:
 * <ul>
 *     <li>Nama service kuota revisi dan nama method untuk membaca sisa kuota per pesanan.</li>
 *     <li>Nama method untuk mengurangi kuota revisi sebanyak 1 (consume/decrement).</li>
 *     <li>Nama method untuk mengembalikan kuota revisi sebanyak 1 (restore/increment) bila penarikan revisi mengembalikan kuota.</li>
 * </ul>
 */
@Component("pbi15RevisionQuotaGateway")
public class DefaultRevisionQuotaGateway implements RevisionQuotaGateway {

    private static final String MODULE_UNAVAILABLE_MESSAGE =
            "Modul kuota revisi belum tersedia pada branch ini";

    @Override
    public int getRemainingQuota(Long orderId) {
        // TODO: Sambungkan ke service kuota revisi milik Steven setelah tersedia di develop.
        throw new AppException(MODULE_UNAVAILABLE_MESSAGE, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Override
    public void consumeQuota(Long orderId) {
        // TODO: Sambungkan ke method pengurangan kuota milik Steven setelah tersedia di develop.
        throw new AppException(MODULE_UNAVAILABLE_MESSAGE, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Override
    public void restoreQuota(Long orderId) {
        // TODO: Sambungkan ke method pengembalian kuota milik Steven setelah tersedia di develop.
        throw new AppException(MODULE_UNAVAILABLE_MESSAGE, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
