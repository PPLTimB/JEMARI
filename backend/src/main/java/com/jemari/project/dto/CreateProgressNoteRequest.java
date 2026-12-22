package com.jemari.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateProgressNoteRequest {

    @NotBlank(message = "Judul catatan progres wajib diisi")
    @Size(max = 150, message = "Judul catatan progres maksimal 150 karakter")
    private String title;

    @NotBlank(message = "Deskripsi catatan progres wajib diisi")
    @Size(max = 5000, message = "Deskripsi catatan progres maksimal 5000 karakter")
    private String description;

    @Min(value = 0, message = "Persentase progres minimal 0%")
    @Max(value = 100, message = "Persentase progres maksimal 100%")
    private Integer progressPercentage = 0;

    @Size(max = 500, message = "Tautan lampiran maksimal 500 karakter")
    private String attachmentUrl;

    public CreateProgressNoteRequest() {
    }

    public CreateProgressNoteRequest(String title,
                                     String description,
                                     Integer progressPercentage,
                                     String attachmentUrl) {
        this.title = title;
        this.description = description;
        this.progressPercentage = progressPercentage;
        this.attachmentUrl = attachmentUrl;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getProgressPercentage() {
        return progressPercentage;
    }

    public void setProgressPercentage(Integer progressPercentage) {
        this.progressPercentage = progressPercentage;
    }

    public String getAttachmentUrl() {
        return attachmentUrl;
    }

    public void setAttachmentUrl(String attachmentUrl) {
        this.attachmentUrl = attachmentUrl;
    }
}
