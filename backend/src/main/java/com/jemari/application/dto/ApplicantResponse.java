
package com.jemari.application.dto;

import java.time.LocalDateTime;

import com.jemari.application.Application;
import com.jemari.profile.FreelancerProfile;
import com.jemari.request.ServiceRequest;

public class ApplicantResponse {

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
    private LocalDateTime appliedAt;

    public ApplicantResponse() {
    }

    public static ApplicantResponse fromEntity(Application application) {
        ApplicantResponse response = new ApplicantResponse();

        response.setApplicationId(application.getId());
        response.setCoverLetter(application.getCoverLetter());
        response.setAppliedAt(application.getCreatedAt());

        ServiceRequest request = application.getServiceRequest();

        if (request != null) {
            response.setRequestId(request.getId());
            response.setRequestTitle(request.getTitle());
        }

        FreelancerProfile freelancer = application.getFreelancerProfile();

        if (freelancer != null) {
            response.setFreelancerProfileId(freelancer.getId());
            response.setFreelancerName(freelancer.getFullName());
            response.setHeadline(freelancer.getHeadline());
            response.setCity(freelancer.getCity());
            response.setProvince(freelancer.getProvince());
            response.setAvatarUrl(freelancer.getAvatarUrl());
        }

        return response;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public String getRequestTitle() {
        return requestTitle;
    }

    public void setRequestTitle(String requestTitle) {
        this.requestTitle = requestTitle;
    }

    public Long getFreelancerProfileId() {
        return freelancerProfileId;
    }

    public void setFreelancerProfileId(Long freelancerProfileId) {
        this.freelancerProfileId = freelancerProfileId;
    }

    public String getFreelancerName() {
        return freelancerName;
    }

    public void setFreelancerName(String freelancerName) {
        this.freelancerName = freelancerName;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getProvince() {
        return province;
    }

    public void setProvince(String province) {
        this.province = province;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public void setCoverLetter(String coverLetter) {
        this.coverLetter = coverLetter;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(LocalDateTime appliedAt) {
        this.appliedAt = appliedAt;
    }
}
