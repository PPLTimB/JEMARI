package com.jemari.revision.gateway;

/**
 * Gerbang integrasi ke modul kuota revisi (milik Steven, PBI-07/PBI-08).
 * Menjadi satu-satunya pintu bagi modul PBI-15 untuk membaca, mengurangi,
 * dan mengembalikan kuota revisi tanpa membuat tabel atau repository ganda.
 */
public interface RevisionQuotaGateway {

    /**
     * Mengambil sisa kuota revisi yang masih tersedia untuk suatu pesanan.
     *
     * @param orderId ID pesanan
     * @return jumlah sisa kuota revisi (>= 0)
     */
    int getRemainingQuota(Long orderId);

    /**
     * Mengurangi kuota revisi sebanyak satu setelah pengajuan revisi berhasil.
     *
     * @param orderId ID pesanan
     */
    void consumeQuota(Long orderId);

    /**
     * Mengembalikan kuota revisi sebanyak satu ketika permintaan revisi ditarik.
     *
     * @param orderId ID pesanan
     */
    void restoreQuota(Long orderId);
}
