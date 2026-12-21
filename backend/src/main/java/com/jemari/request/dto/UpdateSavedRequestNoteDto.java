package com.jemari.request.dto;

import jakarta.validation.constraints.Size;

public class UpdateSavedRequestNoteDto {

    @Size(max = 2000, message = "Catatan maksimal 2000 karakter")
    private String note;

    public UpdateSavedRequestNoteDto() {
    }

    public UpdateSavedRequestNoteDto(String note) {
        this.note = note;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
