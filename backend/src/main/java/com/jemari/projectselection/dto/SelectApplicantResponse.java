package com.jemari.projectselection.dto;

public class SelectApplicantResponse {

    private Long projectId;
    private Long applicationId;
    private Long requestId;
    private String projectStatus;
    private String applicationStatus;
    private String requestStatus;

    public SelectApplicantResponse() {
    }

    public SelectApplicantResponse(Long projectId, Long applicationId, Long requestId,
                                   String projectStatus, String applicationStatus, String requestStatus) {
        this.projectId = projectId;
        this.applicationId = applicationId;
        this.requestId = requestId;
        this.projectStatus = projectStatus;
        this.applicationStatus = applicationStatus;
        this.requestStatus = requestStatus;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public Long getRequestId() {
        return requestId;
    }

    public String getProjectStatus() {
        return projectStatus;
    }

    public String getApplicationStatus() {
        return applicationStatus;
    }

    public String getRequestStatus() {
        return requestStatus;
    }
}