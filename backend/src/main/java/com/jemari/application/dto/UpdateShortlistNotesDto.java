package com.jemari.application.dto;

import jakarta.validation.constraints.Size;

public class UpdateShortlistNotesDto {

    @Size(max = 2000, message = "Catatan maksimal 2000 karakter")
    private String notes;

    public UpdateShortlistNotesDto() {
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
