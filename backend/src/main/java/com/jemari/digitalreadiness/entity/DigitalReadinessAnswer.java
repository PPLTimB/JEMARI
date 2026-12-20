
package com.jemari.digitalreadiness.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "digital_readiness_answers",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_digital_readiness_question",
            columnNames = {"assessment_id", "question_code"}
        )
    }
)
public class DigitalReadinessAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private DigitalReadinessAssessment assessment;

    @Column(name = "question_code", nullable = false, length = 50)
    private String questionCode;

    @Column(name = "answer_value", nullable = false, length = 255)
    private String answerValue;

    @Column(name = "answer_score")
    private Integer answerScore;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public DigitalReadinessAssessment getAssessment() {
        return assessment;
    }

    public void setAssessment(DigitalReadinessAssessment assessment) {
        this.assessment = assessment;
    }

    public String getQuestionCode() {
        return questionCode;
    }

    public void setQuestionCode(String questionCode) {
        this.questionCode = questionCode;
    }

    public String getAnswerValue() {
        return answerValue;
    }

    public void setAnswerValue(String answerValue) {
        this.answerValue = answerValue;
    }

    public Integer getAnswerScore() {
        return answerScore;
    }

    public void setAnswerScore(Integer answerScore) {
        this.answerScore = answerScore;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
