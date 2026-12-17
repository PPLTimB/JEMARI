
package com.jemari.application.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class CreateApplicationDto {

    @NotNull(message = "ID request tidak boleh kosong")
    private Long requestId;

    @NotBlank(message = "Surat penawaran tidak boleh kosong")
    @Size(max = 5000, message = "Surat penawaran maksimal 5000 karakter")
    @JsonAlias({"cover_letter", "surat_penawaran"})
    private String coverLetter;

    @NotNull(message = "Harga penawaran tidak boleh kosong")
    @DecimalMin(value = "1.00", message = "Harga penawaran harus lebih besar dari 0")
    @JsonAlias({"offered_price", "harga_penawaran"})
    private BigDecimal offeredPrice;

    @NotNull(message = "Estimasi durasi tidak boleh kosong")
    @Min(value = 1, message = "Estimasi durasi minimal 1 hari")
    @JsonAlias({"estimated_duration", "estimasi_durasi"})
    private Integer estimatedDuration;

    public CreateApplicationDto() {
    }

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public void setCoverLetter(String coverLetter) {
        this.coverLetter = coverLetter;
    }

    public BigDecimal getOfferedPrice() {
        return offeredPrice;
    }

    public void setOfferedPrice(BigDecimal offeredPrice) {
        this.offeredPrice = offeredPrice;
    }

    public Integer getEstimatedDuration() {
        return estimatedDuration;
    }

    public void setEstimatedDuration(Integer estimatedDuration) {
        this.estimatedDuration = estimatedDuration;
    }
}
