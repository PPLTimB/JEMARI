package com.jemari.revision.dto;

/**
 * DTO respons kelayakan pengajuan revisi pada suatu pesanan (untuk mengontrol tombol Ajukan Revisi di UI).
 */
public record RevisionStatusResponse(
        Long orderId,
        boolean canRequest,
        int remainingQuota,
        String orderStatus,
        String reason
) {
}
