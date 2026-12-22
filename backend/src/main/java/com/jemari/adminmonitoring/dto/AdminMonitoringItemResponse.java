package com.jemari.adminmonitoring.dto;

/**
 * Item pemantauan admin read-only (PBI-29 / JRI-42).
 * type bernilai REQUEST / PROJECT / ESCROW.
 * Tidak menggunakan Lombok — getter/setter ditulis eksplisit.
 */
public class AdminMonitoringItemResponse {

    private Long id;
    private String type; // REQUEST | PROJECT | ESCROW
    private String title;
    private String status;
    private String ownerName;
    private String amount;
    private String createdAt;

    public AdminMonitoringItemResponse() {
    }

    public AdminMonitoringItemResponse(Long id, String type, String title, String status,
                                       String ownerName, String amount, String createdAt) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.status = status;
        this.ownerName = ownerName;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
