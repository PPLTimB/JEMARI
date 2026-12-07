package com.jemari.application.dto;

import com.jemari.application.Shortlist;
import java.time.LocalDateTime;

public class ShortlistResponse {

    private Long shortlistId;
    private Long applicationId;
    private Long requestId;
    private String requestTitle;
    private Long freelancerProfileId;
    private String freelancerName;
    private String headline;
    private String city;
    private String province;
    private String avatarUrl;
    private String coverLetter;
    private String notes;
    private LocalDateTime appliedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ShortlistResponse() {
    }

    public static ShortlistResponse fromEntity(Shortlist shortlist) {
        ShortlistResponse response = new ShortlistResponse();

        response.setShortlistId(shortlist.getId());
        response.setNotes(shortlist.getNotes());
        response.setCreatedAt(shortlist.getCreatedAt());
        response.setUpdatedAt(shortlist.getUpdatedAt());

        ApplicantResponse applicant =
                ApplicantResponse.fromEntity(shortlist.getApplication());

        response.setApplicationId(applicant.getApplicationId());
        response.setRequestId(applicant.getRequestId());
        response.setRequestTitle(applicant.getRequestTitle());
        response.setFreelancerProfileId(applicant.getFreelancerProfileId());
        response.setFreelancerName(applicant.getFreelancerName());
        response.setHeadline(applicant.getHeadline());
        response.setCity(applicant.getCity());
        response.setProvince(applicant.getProvince());
        response.setAvatarUrl(applicant.getAvatarUrl());
        response.setCoverLetter(applicant.getCoverLetter());
        response.setAppliedAt(applicant.getAppliedAt());

        return response;
    }

    public Long getShortlistId() { return shortlistId; }
    public void setShortlistId(Long shortlistId) { this.shortlistId = shortlistId; }

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }

    public String getRequestTitle() { return requestTitle; }
    public void setRequestTitle(String requestTitle) { this.requestTitle = requestTitle; }

    public Long getFreelancerProfileId() { return freelancerProfileId; }
    public void setFreelancerProfileId(Long freelancerProfileId) { this.freelancerProfileId = freelancerProfileId; }

    public String getFreelancerName() { return freelancerName; }
    public void setFreelancerName(String freelancerName) { this.freelancerName = freelancerName; }

    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getCoverLetter() { return coverLetter; }
    public void setCoverLetter(String coverLetter) { this.coverLetter = coverLetter; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
