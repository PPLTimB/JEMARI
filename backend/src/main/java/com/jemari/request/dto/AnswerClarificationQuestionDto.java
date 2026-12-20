package com.jemari.request.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AnswerClarificationQuestionDto {

    @NotBlank(message = "Jawaban klarifikasi wajib diisi")
    @Size(max = 2000, message = "Jawaban klarifikasi maksimal 2000 karakter")
    private String answer;

    public AnswerClarificationQuestionDto() {
    }

    public AnswerClarificationQuestionDto(String answer) {
        this.answer = answer;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }
}
