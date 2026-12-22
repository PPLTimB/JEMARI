package com.jemari.monitoring.dto;

import com.jemari.project.ProjectStatus;
import com.jemari.request.RequestStatus;

public enum MonitoringStatus {
    DIBUKA("Dibuka", 1),
    MENUNGGU_PEMBAYARAN("Menunggu Pembayaran", 0),
    DIPROSES("Diproses", 2),
    SELESAI("Selesai", 3),
    DITUTUP("Ditutup", null),
    DIBATALKAN("Dibatalkan", null);

    private final String label;
    private final Integer progressStep;

    MonitoringStatus(String label, Integer progressStep) {
        this.label = label;
        this.progressStep = progressStep;
    }

    public String getLabel() {
        return label;
    }

    public Integer getProgressStep() {
        return progressStep;
    }

    public static MonitoringStatus fromRequestStatus(RequestStatus status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case OPEN -> DIBUKA;
            case IN_PROGRESS -> DIPROSES;
            case COMPLETED -> SELESAI;
            case CLOSED -> DITUTUP;
        };
    }

    public static MonitoringStatus fromProjectStatus(ProjectStatus status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case MENUNGGU_PEMBAYARAN -> MENUNGGU_PEMBAYARAN;
            case BERJALAN -> DIPROSES;
            case SELESAI -> SELESAI;
            case DIBATALKAN -> DIBATALKAN;
        };
    }
}
