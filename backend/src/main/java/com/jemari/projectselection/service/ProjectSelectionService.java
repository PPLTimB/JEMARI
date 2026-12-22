package com.jemari.projectselection.service;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.projectselection.dto.SelectApplicantRequest;
import com.jemari.projectselection.dto.SelectApplicantResponse;
import com.jemari.projectselection.port.ApplicationSelectionPort;
import com.jemari.projectselection.port.ApplicationSnapshot;
import com.jemari.projectselection.port.ProjectCreationPort;
import com.jemari.projectselection.port.RequestSnapshot;
import com.jemari.projectselection.port.RequestStatusPort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * Service untuk pemilihan pelamar dan pembuatan proyek (PBI-23 / JRI-36 Tahap 2).
 * Mengorkestrasi tiga port: application, request, dan project.
 */
@Service
@Transactional
public class ProjectSelectionService {

    private final ApplicationSelectionPort applicationSelectionPort;
    private final RequestStatusPort requestStatusPort;
    private final ProjectCreationPort projectCreationPort;

    public ProjectSelectionService(ApplicationSelectionPort applicationSelectionPort,
                                   RequestStatusPort requestStatusPort,
                                   ProjectCreationPort projectCreationPort) {
        this.applicationSelectionPort = applicationSelectionPort;
        this.requestStatusPort = requestStatusPort;
        this.projectCreationPort = projectCreationPort;
    }

    /**
     * Pilih satu pelamar untuk request, lalu buat proyek dari lamarannya.
     * Alur validasi berurutan:
     * 1. Cari lamaran via ApplicationSelectionPort (404 jika tidak ada)
     * 2. Cari request via RequestStatusPort (404 jika tidak ada)
     * 3. Verifikasi pemilik request (403 jika bukan owner)
     * 4. Validasi status request harus OPEN (400 jika bukan)
     * 5. Validasi status lamaran harus PENDING (400 jika WITHDRAWN/REJECTED, 409 jika ACCEPTED)
     * 6. Terima lamaran dan tolak sisanya via application port
     * 7. Tandai request sebagai IN_PROGRESS via request port
     * 8. Buat proyek dari lamaran via project port
     * 9. Kembalikan SelectApplicantResponse
     */
    public SelectApplicantResponse selectApplicant(Long userId, SelectApplicantRequest req) {
        // 1. Cari lamaran via ApplicationSelectionPort.findById
        ApplicationSnapshot application =
                applicationSelectionPort.findById(req.getApplicationId());
        if (application == null) {
            throw new ResourceNotFoundException(
                    "Lamaran dengan ID " + req.getApplicationId() + " tidak ditemukan");
        }

        // 2. Cari request via RequestStatusPort.findById
        RequestSnapshot request =
                requestStatusPort.findById(application.getRequestId());
        if (request == null) {
            throw new ResourceNotFoundException(
                    "Request dengan ID " + application.getRequestId() + " tidak ditemukan");
        }

        // 3. Verifikasi request.ownerUserId sama dengan userId
        if (!Objects.equals(request.getOwnerUserId(), userId)) {
            throw new AccessDeniedException("Anda bukan pemilik request ini");
        }

        // 4. Validasi status request harus OPEN
        if (!"OPEN".equals(request.getStatus())) {
            throw new AppException(
                    "Request tidak dapat dipilih karena status saat ini bukan OPEN (status: "
                            + request.getStatus() + ")",
                    HttpStatus.BAD_REQUEST);
        }

        // 5. Validasi status lamaran harus PENDING
        String appStatus = application.getStatus();
        if ("WITHDRAWN".equals(appStatus) || "REJECTED".equals(appStatus)) {
            throw new AppException(
                    "Lamaran dengan status " + appStatus + " tidak dapat dipilih",
                    HttpStatus.BAD_REQUEST);
        }
        if ("ACCEPTED".equals(appStatus)) {
            throw new AppException(
                    "Lamaran sudah telah diterima sebelumnya",
                    HttpStatus.CONFLICT);
        }

        // 6. Panggil applicationSelectionPort.acceptAndRejectOthers
        applicationSelectionPort.acceptAndRejectOthers(request.getId(), application.getId());

        // 7. Panggil requestStatusPort.markInProgress
        requestStatusPort.markInProgress(request.getId());

        // 8. Panggil projectCreationPort.createFromApplication
        Long projectId = projectCreationPort.createFromApplication(application.getId(), req.getNotes());

        // 9. Kembalikan SelectApplicantResponse
        return new SelectApplicantResponse(
                projectId,
                application.getId(),
                request.getId(),
                "MENUNGGU_PEMBAYARAN",
                "ACCEPTED",
                "IN_PROGRESS"
        );
    }
}