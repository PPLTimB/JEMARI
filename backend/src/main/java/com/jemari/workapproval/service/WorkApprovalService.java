package com.jemari.workapproval.service;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.escrow.EscrowService;
import com.jemari.escrow.EscrowStatus;
import com.jemari.escrow.EscrowTransaction;
import com.jemari.project.Project;
import com.jemari.project.ProjectService;
import com.jemari.project.ProjectStatus;
import com.jemari.workapproval.dto.WorkApprovalResponse;
import com.jemari.workapproval.entity.WorkApproval;
import com.jemari.workapproval.port.DeliverableApprovalPort;
import com.jemari.workapproval.port.NotifierPort;
import com.jemari.workapproval.port.WorkApprovalPort;
import com.jemari.workapproval.repository.WorkApprovalRepository;
import com.jemari.workresult.service.WorkResultFileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service untuk work approval (PBI-24 / JRI-37 Tahap 2).
 *
 * <p>Semua operasi berjalan dalam SATU transaksi (@Transactional di class-level,
 * tanpa REQUIRES_NEW). Alur approve():
 * 1. ambil project (ResourceNotFoundException 404 bila tidak ada)
 * 2. validasi pemilik = UMKM pemilik proyek (AccessDeniedException 403)
 * 3. project SELESAI -> AppException 409
 * 4. project bukan BERJALAN -> AppException 400
 * 5. wajib ada work result file -> AppException 400
 * 6. cari escrow DITAHAN milik proyek -> AppException 400 bila tak ada/tidak DITAHAN
 * 7. simpan WorkApproval (amountReleased = escrow.getTotalAmount(), BigDecimal)
 * 8. deliverableApprovalPort.approveAll(projectId)
 * 9. escrowService.releaseSecondPayment(escrow.getId()) -> escrow DILEPAS, project SELESAI
 * 10. notifierPort.notify(freelancer, ...) dalam try/catch: gagal cukup log error, tidak rollback
 * 11. return WorkApprovalResponse status "SELESAI"
 */
@Service
@Transactional
public class WorkApprovalService implements WorkApprovalPort {

    private static final Logger log = LoggerFactory.getLogger(WorkApprovalService.class);

    private static final String TYPE_WORK_APPROVAL_SUCCESS = "WORK_APPROVAL_SUCCESS";
    private static final String STATUS_SELESAI = "SELESAI";

    private final WorkApprovalRepository workApprovalRepository;
    private final ProjectService projectService;
    private final EscrowService escrowService;
    private final WorkResultFileService workResultFileService;
    private final DeliverableApprovalPort deliverableApprovalPort;
    private final NotifierPort notifierPort;

    public WorkApprovalService(
            WorkApprovalRepository workApprovalRepository,
            ProjectService projectService,
            EscrowService escrowService,
            WorkResultFileService workResultFileService,
            DeliverableApprovalPort deliverableApprovalPort,
            NotifierPort notifierPort) {
        this.workApprovalRepository = workApprovalRepository;
        this.projectService = projectService;
        this.escrowService = escrowService;
        this.workResultFileService = workResultFileService;
        this.deliverableApprovalPort = deliverableApprovalPort;
        this.notifierPort = notifierPort;
    }

    @Override
    public WorkApprovalResponse approve(Long projectId, Long userId, String note) {
        // 1. Ambil proyek (ResourceNotFoundException 404 bila tidak ada)
        Project project = projectService.getById(projectId);

        // 2. Hanya UMKM pemilik proyek yang boleh menyetujui
        if (!project.getUmkmProfile().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Anda tidak berhak menyetujui proyek ini");
        }

        // 3. Proyek yang sudah SELESAI -> konflik
        if (project.getStatus() == ProjectStatus.SELESAI) {
            throw new AppException(
                    "Persetujuan tidak dapat dilakukan karena proyek sudah berstatus SELESAI",
                    HttpStatus.CONFLICT);
        }

        // 4. Proyek harus BERJALAN
        if (project.getStatus() != ProjectStatus.BERJALAN) {
            throw new AppException(
                    "Proyek harus berstatus BERJALAN untuk bisa disetujui (status saat ini: "
                            + project.getStatus() + ")",
                    HttpStatus.BAD_REQUEST);
        }

        // 5. Wajib ada work result file sebagai bukti pekerjaan
        if (workResultFileService.getFiles(projectId, userId).isEmpty()) {
            throw new AppException(
                    "Proyek belum memiliki work result file (bukti pekerjaan) sehingga tidak bisa disetujui",
                    HttpStatus.BAD_REQUEST);
        }

        // 6. Cari escrow milik proyek yang berstatus DITAHAN
        List<EscrowTransaction> escrows =
                escrowService.getByUmkmProfileId(project.getUmkmProfile().getId());
        EscrowTransaction escrow = escrows.stream()
                .filter(item -> item.getProject().getId().equals(projectId))
                .findFirst()
                .orElseThrow(() -> new AppException(
                        "Tidak ada escrow untuk proyek ID " + projectId,
                        HttpStatus.BAD_REQUEST));

        if (escrow.getStatus() != EscrowStatus.DITAHAN) {
            throw new AppException(
                    "Escrow proyek tidak berstatus DITAHAN sehingga tidak bisa dilepas "
                            + "(status saat ini: " + escrow.getStatus() + ")",
                    HttpStatus.BAD_REQUEST);
        }

        // 7. Simpan WorkApproval (amountReleased = total escrow, BigDecimal)
        WorkApproval workApproval = new WorkApproval();
        workApproval.setProjectId(projectId);
        workApproval.setApprovedByUserId(userId);
        workApproval.setApprovedAt(LocalDateTime.now());
        workApproval.setNote(note);
        workApproval.setAmountReleased(escrow.getTotalAmount());
        workApproval.setCreatedAt(LocalDateTime.now());
        WorkApproval saved = workApprovalRepository.save(workApproval);

        // 8. Setujui semua deliverable (fallback no-op + WARN bila belum ada adapter nyata)
        deliverableApprovalPort.approveAll(projectId);

        // 9. Lepas pembayaran kedua: escrow -> DILEPAS & releasedAt, project -> SELESAI
        // (ditangani DefaultEscrowService.releaseSecondPayment; jangan panggil projectService.updateStatus)
        escrowService.releaseSecondPayment(escrow.getId());

        // 10. Notifikasi ke freelancer; kegagalan tidak membatalkan transaksi (cukup log error)
        try {
            notifierPort.notify(
                    project.getServicePackage().getFreelancerId(),
                    TYPE_WORK_APPROVAL_SUCCESS,
                    projectId);
        } catch (Exception e) {
            log.error("Gagal mengirim notifikasi {} untuk projectId={}: {}",
                    TYPE_WORK_APPROVAL_SUCCESS, projectId, e.getMessage(), e);
        }

        // 11. Response
        return new WorkApprovalResponse(
                saved.getProjectId(),
                STATUS_SELESAI,
                saved.getApprovedAt(),
                saved.getAmountReleased());
    }

    @Override
    public WorkApprovalResponse getByProjectId(Long projectId, Long userId, boolean isAdmin) {
        // Ambil proyek lebih dulu (ResourceNotFoundException 404 bila tidak ada)
        // untuk validasi akses: pemilik UMKM, freelancer proyek, atau ADMIN
        Project project = projectService.getById(projectId);

        boolean isUmkmOwner = project.getUmkmProfile().getUser().getId().equals(userId);
        boolean isFreelancer = project.getServicePackage().getFreelancerId().equals(userId);

        if (!isAdmin && !isUmkmOwner && !isFreelancer) {
            throw new AccessDeniedException(
                    "Anda tidak memiliki akses untuk melihat work approval proyek ini");
        }

        WorkApproval workApproval = workApprovalRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Work approval untuk proyek ID " + projectId + " tidak ditemukan"));

        return new WorkApprovalResponse(
                workApproval.getProjectId(),
                project.getStatus().name(),
                workApproval.getApprovedAt(),
                workApproval.getAmountReleased());
    }
}