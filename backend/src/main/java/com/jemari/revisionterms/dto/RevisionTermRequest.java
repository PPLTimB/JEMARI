package com.jemari.revisionterms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class RevisionTermRequest {

    @NotNull(message = "Paket jasa wajib dipilih")
    @Positive(message = "ID paket jasa tidak valid")
    private Long servicePackageId;

    @NotNull(message = "Kuota revisi wajib diisi")
    @Min(value = 0, message = "Kuota revisi minimal 0")
    private Integer revisionQuota;

    @NotNull(message = "Batas waktu revisi wajib diisi")
    @Min(value = 1, message = "Batas waktu revisi minimal 1 hari")
    private Integer revisionDeadlineDays;

    public RevisionTermRequest() {
    }

    public Long getServicePackageId() {
        return servicePackageId;
    }

    public void setServicePackageId(Long servicePackageId) {
        this.servicePackageId = servicePackageId;
    }

    public Integer getRevisionQuota() {
        return revisionQuota;
    }

    public void setRevisionQuota(Integer revisionQuota) {
        this.revisionQuota = revisionQuota;
    }

    public Integer getRevisionDeadlineDays() {
        return revisionDeadlineDays;
    }

    public void setRevisionDeadlineDays(Integer revisionDeadlineDays) {
        this.revisionDeadlineDays = revisionDeadlineDays;
    }
}