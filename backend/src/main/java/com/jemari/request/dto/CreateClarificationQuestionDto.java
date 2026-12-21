package com.jemari.request.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateClarificationQuestionDto {

    @NotBlank(message = "Pertanyaan klarifikasi wajib diisi")
    @Size(max = 2000, message = "Pertanyaan klarifikasi maksimal 2000 karakter")
    private String question;

    public CreateClarificationQuestionDto() {
    }

    public CreateClarificationQuestionDto(String question) {
        this.question = question;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }
}
