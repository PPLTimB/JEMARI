
package com.jemari.paidaddon.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class PaidAddonRequest {

    @NotNull(message = "ID paket jasa wajib diisi")
    private Long servicePackageId;

    @NotBlank(message = "Nama add-on wajib diisi")
    @Size(max = 150, message = "Nama add-on maksimal 150 karakter")
    private String name;

    private String description;

    @NotNull(message = "Harga add-on wajib diisi")
    @DecimalMin(value = "0.01", message = "Harga add-on harus lebih dari 0")
    private BigDecimal price;

    public Long getServicePackageId() {
        return servicePackageId;
    }

    public void setServicePackageId(Long servicePackageId) {
        this.servicePackageId = servicePackageId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
