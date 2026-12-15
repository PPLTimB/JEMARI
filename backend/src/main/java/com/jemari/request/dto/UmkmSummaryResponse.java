package com.jemari.request.dto;

import com.jemari.umkm.BusinessScale;
import com.jemari.umkm.UmkmProfile;

public class UmkmSummaryResponse {

    private Long id;
    private String businessName;
    private String category;
    private String businessScale;
    private String businessScaleLabel;
    private String description;
    private String logoUrl;

    public UmkmSummaryResponse() {
    }

    public static UmkmSummaryResponse fromEntity(UmkmProfile profile) {
        if (profile == null) {
            return null;
        }
        UmkmSummaryResponse dto = new UmkmSummaryResponse();
        dto.setId(profile.getId());
        dto.setBusinessName(profile.getBusinessName());
        dto.setCategory(profile.getCategory());
        if (profile.getBusinessScale() != null) {
            dto.setBusinessScale(profile.getBusinessScale().name());
            dto.setBusinessScaleLabel(resolveScaleLabel(profile.getBusinessScale()));
        }
        dto.setDescription(profile.getDescription());
        dto.setLogoUrl(resolveLogoUrl(profile.getLogoUrl()));
        return dto;
    }

    private static String resolveScaleLabel(BusinessScale scale) {
        return switch (scale) {
            case MIKRO -> "Usaha Mikro";
            case KECIL -> "Usaha Kecil";
            case MENENGAH -> "Usaha Menengah";
            case BESAR -> "Usaha Besar";
        };
    }

    private static String resolveLogoUrl(String rawLogoUrl) {
        if (rawLogoUrl == null || rawLogoUrl.isBlank()) {
            return null;
        }
        String trimmed = rawLogoUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("/")) {
            return trimmed;
        }
        return "/uploads/" + trimmed;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getBusinessScale() {
        return businessScale;
    }

    public void setBusinessScale(String businessScale) {
        this.businessScale = businessScale;
    }

    public String getBusinessScaleLabel() {
        return businessScaleLabel;
    }

    public void setBusinessScaleLabel(String businessScaleLabel) {
        this.businessScaleLabel = businessScaleLabel;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }
}
