package com.jemari.request.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SaveRequestDto {

    @NotNull(message = "ID request wajib diisi")
    private Long requestId;

    @Size(max = 2000, message = "Catatan maksimal 2000 karakter")
    private String note;

    public SaveRequestDto() {
    }

    public SaveRequestDto(Long requestId, String note) {
        this.requestId = requestId;
        this.note = note;
    }

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
