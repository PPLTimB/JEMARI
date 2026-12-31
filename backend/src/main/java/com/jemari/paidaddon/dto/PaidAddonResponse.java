
package com.jemari.paidaddon.dto;

import com.jemari.paidaddon.entity.PaidAddon;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaidAddonResponse {

    private Long id;
    private Long servicePackageId;
    private String name;
    private String description;
    private BigDecimal price;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PaidAddonResponse fromEntity(PaidAddon addon) {
        PaidAddonResponse response = new PaidAddonResponse();

        response.setId(addon.getId());
        response.setServicePackageId(addon.getServicePackageId());
        response.setName(addon.getName());
        response.setDescription(addon.getDescription());
        response.setPrice(addon.getPrice());
        response.setIsActive(addon.getIsActive());
        response.setCreatedAt(addon.getCreatedAt());
        response.setUpdatedAt(addon.getUpdatedAt());

        return response;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getServicePackageId() { return servicePackageId; }
    public void setServicePackageId(Long servicePackageId) {
        this.servicePackageId = servicePackageId;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
