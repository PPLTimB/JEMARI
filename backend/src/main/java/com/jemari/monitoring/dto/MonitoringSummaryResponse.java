package com.jemari.monitoring.dto;

public class MonitoringSummaryResponse {

    // Agregat terpadu (lintas Request + Proyek)
    private long totalItems;
    private long dibukaCount;
    private long diprosesCount;
    private long selesaiCount;
    private long menungguPembayaranCount;
    private long ditutupCount;
    private long dibatalkanCount;

    // Rincian Request
    private long totalRequests;
    private long openRequests;
    private long inProgressRequests;
    private long completedRequests;
    private long closedRequests;
    private long inactiveRequests;

    // Rincian Pelamar (untuk semua Request milik UMKM ini)
    private long totalApplicants;
    private long totalAllApplicants;
    private long pendingApplicants;
    private long acceptedApplicants;
    private long rejectedApplicants;
    private long withdrawnApplicants;

    // Rincian Proyek
    private long totalProjects;
    private long awaitingPaymentProjects;
    private long runningProjects;
    private long completedProjects;
    private long cancelledProjects;
    private long approvedWorkProjects;

    public MonitoringSummaryResponse() {
    }

    public long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(long totalItems) {
        this.totalItems = totalItems;
    }

    public long getDibukaCount() {
        return dibukaCount;
    }

    public void setDibukaCount(long dibukaCount) {
        this.dibukaCount = dibukaCount;
    }

    public long getDiprosesCount() {
        return diprosesCount;
    }

    public void setDiprosesCount(long diprosesCount) {
        this.diprosesCount = diprosesCount;
    }

    public long getSelesaiCount() {
        return selesaiCount;
    }

    public void setSelesaiCount(long selesaiCount) {
        this.selesaiCount = selesaiCount;
    }

    public long getMenungguPembayaranCount() {
        return menungguPembayaranCount;
    }

    public void setMenungguPembayaranCount(long menungguPembayaranCount) {
        this.menungguPembayaranCount = menungguPembayaranCount;
    }

    public long getDitutupCount() {
        return ditutupCount;
    }

    public void setDitutupCount(long ditutupCount) {
        this.ditutupCount = ditutupCount;
    }

    public long getDibatalkanCount() {
        return dibatalkanCount;
    }

    public void setDibatalkanCount(long dibatalkanCount) {
        this.dibatalkanCount = dibatalkanCount;
    }

    public long getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(long totalRequests) {
        this.totalRequests = totalRequests;
    }

    public long getOpenRequests() {
        return openRequests;
    }

    public void setOpenRequests(long openRequests) {
        this.openRequests = openRequests;
    }

    public long getInProgressRequests() {
        return inProgressRequests;
    }

    public void setInProgressRequests(long inProgressRequests) {
        this.inProgressRequests = inProgressRequests;
    }

    public long getCompletedRequests() {
        return completedRequests;
    }

    public void setCompletedRequests(long completedRequests) {
        this.completedRequests = completedRequests;
    }

    public long getClosedRequests() {
        return closedRequests;
    }

    public void setClosedRequests(long closedRequests) {
        this.closedRequests = closedRequests;
    }

    public long getInactiveRequests() {
        return inactiveRequests;
    }

    public void setInactiveRequests(long inactiveRequests) {
        this.inactiveRequests = inactiveRequests;
    }

    public long getTotalApplicants() {
        return totalApplicants;
    }

    public void setTotalApplicants(long totalApplicants) {
        this.totalApplicants = totalApplicants;
    }

    public long getTotalAllApplicants() {
        return totalAllApplicants;
    }

    public void setTotalAllApplicants(long totalAllApplicants) {
        this.totalAllApplicants = totalAllApplicants;
    }

    public long getPendingApplicants() {
        return pendingApplicants;
    }

    public void setPendingApplicants(long pendingApplicants) {
        this.pendingApplicants = pendingApplicants;
    }

    public long getAcceptedApplicants() {
        return acceptedApplicants;
    }

    public void setAcceptedApplicants(long acceptedApplicants) {
        this.acceptedApplicants = acceptedApplicants;
    }

    public long getRejectedApplicants() {
        return rejectedApplicants;
    }

    public void setRejectedApplicants(long rejectedApplicants) {
        this.rejectedApplicants = rejectedApplicants;
    }

    public long getWithdrawnApplicants() {
        return withdrawnApplicants;
    }

    public void setWithdrawnApplicants(long withdrawnApplicants) {
        this.withdrawnApplicants = withdrawnApplicants;
    }

    public long getTotalProjects() {
        return totalProjects;
    }

    public void setTotalProjects(long totalProjects) {
        this.totalProjects = totalProjects;
    }

    public long getAwaitingPaymentProjects() {
        return awaitingPaymentProjects;
    }

    public void setAwaitingPaymentProjects(long awaitingPaymentProjects) {
        this.awaitingPaymentProjects = awaitingPaymentProjects;
    }

    public long getRunningProjects() {
        return runningProjects;
    }

    public void setRunningProjects(long runningProjects) {
        this.runningProjects = runningProjects;
    }

    public long getCompletedProjects() {
        return completedProjects;
    }

    public void setCompletedProjects(long completedProjects) {
        this.completedProjects = completedProjects;
    }

    public long getCancelledProjects() {
        return cancelledProjects;
    }

    public void setCancelledProjects(long cancelledProjects) {
        this.cancelledProjects = cancelledProjects;
    }

    public long getApprovedWorkProjects() {
        return approvedWorkProjects;
    }

    public void setApprovedWorkProjects(long approvedWorkProjects) {
        this.approvedWorkProjects = approvedWorkProjects;
    }
}
