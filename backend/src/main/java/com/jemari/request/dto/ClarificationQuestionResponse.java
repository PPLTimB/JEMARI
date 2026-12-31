package com.jemari.request.dto;

import com.jemari.profile.FreelancerProfile;
import com.jemari.request.entity.ClarificationQuestion;

import java.time.LocalDateTime;

public class ClarificationQuestionResponse {

    private Long id;
    private Long requestId;
    private Long freelancerProfileId;
    private Long freelancerUserId;
    private String freelancerName;
    private String freelancerAvatarUrl;
    private String question;
    private String answer;
    private boolean answered;
    private LocalDateTime answeredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ClarificationQuestionResponse fromEntity(ClarificationQuestion entity) {
        ClarificationQuestionResponse dto = new ClarificationQuestionResponse();
        dto.setId(entity.getId());
        if (entity.getRequest() != null) {
            dto.setRequestId(entity.getRequest().getId());
        }
        FreelancerProfile profile = entity.getFreelancerProfile();
        if (profile != null) {
            dto.setFreelancerProfileId(profile.getId());
            if (profile.getUser() != null) {
                dto.setFreelancerUserId(profile.getUser().getId());
            }
            dto.setFreelancerName(profile.getFullName());
            dto.setFreelancerAvatarUrl(profile.getAvatarUrl());
        }
        dto.setQuestion(entity.getQuestion());
        dto.setAnswer(entity.getAnswer());
        dto.setAnswered(entity.isAnswered());
        dto.setAnsweredAt(entity.getAnsweredAt());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public Long getFreelancerProfileId() {
        return freelancerProfileId;
    }

    public void setFreelancerProfileId(Long freelancerProfileId) {
        this.freelancerProfileId = freelancerProfileId;
    }

    public Long getFreelancerUserId() {
        return freelancerUserId;
    }

    public void setFreelancerUserId(Long freelancerUserId) {
        this.freelancerUserId = freelancerUserId;
    }

    public String getFreelancerName() {
        return freelancerName;
    }

    public void setFreelancerName(String freelancerName) {
        this.freelancerName = freelancerName;
    }

    public String getFreelancerAvatarUrl() {
        return freelancerAvatarUrl;
    }

    public void setFreelancerAvatarUrl(String freelancerAvatarUrl) {
        this.freelancerAvatarUrl = freelancerAvatarUrl;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public boolean isAnswered() {
        return answered;
    }

    public void setAnswered(boolean answered) {
        this.answered = answered;
    }

    public LocalDateTime getAnsweredAt() {
        return answeredAt;
    }

    public void setAnsweredAt(LocalDateTime answeredAt) {
        this.answeredAt = answeredAt;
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
}
