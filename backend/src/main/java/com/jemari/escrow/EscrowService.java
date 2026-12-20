package com.jemari.escrow;

import com.jemari.project.Project;

import java.util.List;

public interface EscrowService {

    /**
     * PBI-14: UMKM membayar DP 50% untuk sebuah project.
     * Efek samping: project.status diubah menjadi BERJALAN.
     */
    EscrowTransaction payDp(Project project);

    EscrowTransaction getById(Long escrowId);

    List<EscrowTransaction> getByUmkmProfileId(Long umkmProfileId);

    /**
     * PBI-14: UMKM membatalkan DP selama masih berstatus DITAHAN.
     * Efek samping: project.status dikembalikan ke MENUNGGU_PEMBAYARAN.
     */
    EscrowTransaction cancel(Long escrowId);

    /**
     * KONTRAK dengan PBI-24 (Ignatius): dipanggil dari WorkApprovalService
     * setelah UMKM menyetujui hasil kerja akhir. BUKAN endpoint HTTP —
     * hanya dipanggil secara internal antar-Service.
     * Efek samping: project.status diubah menjadi SELESAI.
     *
     * Nama method ini adalah KONTRAK FINAL yang harus dipakai Ignatius —
     * jangan diubah namanya tanpa koordinasi ulang.
     */
    EscrowTransaction releaseSecondPayment(Long escrowId);
}
