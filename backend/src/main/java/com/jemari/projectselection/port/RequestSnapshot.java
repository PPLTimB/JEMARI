package com.jemari.projectselection.port;

public class RequestSnapshot {

    private Long id;
    private Long ownerUserId;
    private String status;

    public RequestSnapshot() {
    }

    public RequestSnapshot(Long id, Long ownerUserId, String status) {
        this.id = id;
        this.ownerUserId = ownerUserId;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(Long ownerUserId) {
        this.ownerUserId = ownerUserId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}