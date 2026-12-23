package com.jemari.adminmonitoring.dto;

/**
 * Ringkasan pemantauan admin read-only (PBI-29 / JRI-42).
 * Tidak menggunakan Lombok — getter/setter ditulis eksplisit.
 */
public class AdminMonitoringSummaryResponse {

    private long totalRequests;
    private long totalProjects;
    private long totalEscrows;
    private long openRequests;
    private long activeProjects;
    private long heldEscrows;
    private long releasedEscrows;

    public AdminMonitoringSummaryResponse() {
    }

    public AdminMonitoringSummaryResponse(long totalRequests, long totalProjects, long totalEscrows,
                                          long openRequests, long activeProjects, long heldEscrows,
                                          long releasedEscrows) {
        this.totalRequests = totalRequests;
        this.totalProjects = totalProjects;
        this.totalEscrows = totalEscrows;
        this.openRequests = openRequests;
        this.activeProjects = activeProjects;
        this.heldEscrows = heldEscrows;
        this.releasedEscrows = releasedEscrows;
    }

    public long getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(long totalRequests) {
        this.totalRequests = totalRequests;
    }

    public long getTotalProjects() {
        return totalProjects;
    }

    public void setTotalProjects(long totalProjects) {
        this.totalProjects = totalProjects;
    }

    public long getTotalEscrows() {
        return totalEscrows;
    }

    public void setTotalEscrows(long totalEscrows) {
        this.totalEscrows = totalEscrows;
    }

    public long getOpenRequests() {
        return openRequests;
    }

    public void setOpenRequests(long openRequests) {
        this.openRequests = openRequests;
    }

    public long getActiveProjects() {
        return activeProjects;
    }

    public void setActiveProjects(long activeProjects) {
        this.activeProjects = activeProjects;
    }

    public long getHeldEscrows() {
        return heldEscrows;
    }

    public void setHeldEscrows(long heldEscrows) {
        this.heldEscrows = heldEscrows;
    }

    public long getReleasedEscrows() {
        return releasedEscrows;
    }

    public void setReleasedEscrows(long releasedEscrows) {
        this.releasedEscrows = releasedEscrows;
    }
}
