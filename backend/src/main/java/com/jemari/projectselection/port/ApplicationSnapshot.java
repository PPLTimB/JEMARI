package com.jemari.projectselection.port;

public class ApplicationSnapshot {

    private Long id;
    private Long requestId;
    private Long freelancerId;
    private String status;

    public ApplicationSnapshot() {
    }

    public ApplicationSnapshot(Long id, Long requestId, Long freelancerId, String status) {
        this.id = id;
        this.requestId = requestId;
        this.freelancerId = freelancerId;
        this.status = status;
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

    public Long getFreelancerId() {
        return freelancerId;
    }

    public void setFreelancerId(Long freelancerId) {
        this.freelancerId = freelancerId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}