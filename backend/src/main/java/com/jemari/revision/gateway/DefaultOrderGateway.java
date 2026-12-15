package com.jemari.revision.gateway;

import com.jemari.common.exception.AppException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Implementasi sementara {@link OrderGateway} karena modul pesanan/proyek
 * (milik Arsya, PBI-13/PBI-23) belum tersedia di branch ini.
 *
 * <p>Bagian yang menunggu kesepakatan dengan Arsya (dan Steven untuk status hasil kerja PBI-20):
 * <ul>
 *     <li>Nama service pesanan/proyek dan method untuk mengambil detail pesanan beserta pemilik UMKM dan freelancer-nya.</li>
 *     <li>Nilai enum/string persis untuk status "menunggu persetujuan" dan "revisi".</li>
 *     <li>Nama method untuk mengubah status pesanan menjadi "revisi".</li>
 * </ul>
 */
@Component("pbi15OrderGateway")
public class DefaultOrderGateway implements OrderGateway {

    private static final String MODULE_UNAVAILABLE_MESSAGE =
            "Modul pesanan belum tersedia pada branch ini";

    @Override
    public Optional<OrderSnapshot> getOrder(Long orderId) {
        // TODO: Sambungkan ke service pesanan milik Arsya setelah tersedia di develop.
        throw new AppException(MODULE_UNAVAILABLE_MESSAGE, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Override
    public void markOrderInRevision(Long orderId) {
        // TODO: Sambungkan ke method perubahan status pesanan menjadi "revisi" milik Arsya.
        throw new AppException(MODULE_UNAVAILABLE_MESSAGE, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
