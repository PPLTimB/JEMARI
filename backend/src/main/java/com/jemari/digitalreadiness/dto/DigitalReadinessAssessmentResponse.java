
package com.jemari.digitalreadiness.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class DigitalReadinessAssessmentResponse {

    private Long id;
    private BigDecimal totalScore;
    private String readinessLevel;
    private String status;
    private LocalDateTime assessedAt;
    private List<DigitalReadinessAnswerRequest> answers;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(BigDecimal totalScore) {
        this.totalScore = totalScore;
    }

    public String getReadinessLevel() {
        return readinessLevel;
    }

    public void setReadinessLevel(String readinessLevel) {
        this.readinessLevel = readinessLevel;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getAssessedAt() {
        return assessedAt;
    }

    public void setAssessedAt(LocalDateTime assessedAt) {
        this.assessedAt = assessedAt;
    }

    public List<DigitalReadinessAnswerRequest> getAnswers() {
        return answers;
    }

    public void setAnswers(List<DigitalReadinessAnswerRequest> answers) {
        this.answers = answers;
    }
}
