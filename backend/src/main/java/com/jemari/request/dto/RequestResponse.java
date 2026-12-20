package com.jemari.request.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jemari.request.RequestStatus;
import com.jemari.request.ServiceRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RequestResponse {

    private Long id;
    private Long umkmProfileId;
    private Long umkmUserId;
    private String businessName;
    private String title;
    private String category;
    private String description;
    private BigDecimal budget;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate deadline;
    private RequestStatus status;
    private String statusLabel;
    private boolean active;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    // Tambahan helper field agar cocok dengan frontend RequestDetail.vue
    private String judul;
    private String kategori;
    private String deskripsi;
    private BigDecimal harga;

    // PBI 17: Info ringkas UMKM, foto referensi, ketersediaan, dan status simpanan Freelancer
    private UmkmSummaryResponse umkm;
    private List<RequestReferencePhotoResponse> referencePhotos = new ArrayList<>();
    private boolean available;
    private String availabilityMessage;
    private boolean saved;
    private Long savedRequestId;
    private String savedNote;

    public RequestResponse() {
    }

    public static RequestResponse fromEntity(ServiceRequest entity) {
        RequestResponse dto = new RequestResponse();
        dto.setId(entity.getId());
        if (entity.getUmkmProfile() != null) {
            dto.setUmkmProfileId(entity.getUmkmProfile().getId());
            if (entity.getUmkmProfile().getUser() != null) {
                dto.setUmkmUserId(entity.getUmkmProfile().getUser().getId());
            }
            dto.setBusinessName(entity.getUmkmProfile().getBusinessName());
            dto.setUmkm(UmkmSummaryResponse.fromEntity(entity.getUmkmProfile()));
        }
        dto.setTitle(entity.getTitle());
        dto.setCategory(entity.getCategory());
        dto.setDescription(entity.getDescription());
        dto.setBudget(entity.getBudget());
        dto.setDeadline(entity.getDeadline());
        dto.setStatus(entity.getStatus());
        dto.setStatusLabel(resolveStatusLabel(entity.getStatus()));
        dto.setActive(entity.isActive());
        boolean isOpen = entity.isActive() && entity.getStatus() == RequestStatus.OPEN;
        dto.setAvailable(isOpen);
        dto.setAvailabilityMessage(isOpen ? null : "Request tidak lagi tersedia");
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());

        // Alias field
        dto.setJudul(entity.getTitle());
        dto.setKategori(entity.getCategory());
        dto.setDeskripsi(entity.getDescription());
        dto.setHarga(entity.getBudget());
        return dto;
    }

    private static String resolveStatusLabel(RequestStatus status) {
        if (status == null) return "-";
        return switch (status) {
            case OPEN -> "Dibuka";
            case IN_PROGRESS -> "Diproses";
            case COMPLETED -> "Selesai";
            case CLOSED -> "Ditutup";
        };
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUmkmProfileId() {
        return umkmProfileId;
    }

    public void setUmkmProfileId(Long umkmProfileId) {
        this.umkmProfileId = umkmProfileId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public void setBudget(BigDecimal budget) {
        this.budget = budget;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public void setStatusLabel(String statusLabel) {
        this.statusLabel = statusLabel;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        this.judul = judul;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public BigDecimal getHarga() {
        return harga;
    }

    public void setHarga(BigDecimal harga) {
        this.harga = harga;
    }

    public UmkmSummaryResponse getUmkm() {
        return umkm;
    }

    public void setUmkm(UmkmSummaryResponse umkm) {
        this.umkm = umkm;
    }

    public List<RequestReferencePhotoResponse> getReferencePhotos() {
        return referencePhotos;
    }

    public void setReferencePhotos(List<RequestReferencePhotoResponse> referencePhotos) {
        this.referencePhotos = referencePhotos != null ? referencePhotos : new ArrayList<>();
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getAvailabilityMessage() {
        return availabilityMessage;
    }

    public void setAvailabilityMessage(String availabilityMessage) {
        this.availabilityMessage = availabilityMessage;
    }

    public boolean isSaved() {
        return saved;
    }

    public void setSaved(boolean saved) {
        this.saved = saved;
    }

    public Long getSavedRequestId() {
        return savedRequestId;
    }

    public void setSavedRequestId(Long savedRequestId) {
        this.savedRequestId = savedRequestId;
    }

    public String getSavedNote() {
        return savedNote;
    }

    public void setSavedNote(String savedNote) {
        this.savedNote = savedNote;
    }

    public Long getUmkmUserId() {
        return umkmUserId;
    }

    public void setUmkmUserId(Long umkmUserId) {
        this.umkmUserId = umkmUserId;
    }
}
