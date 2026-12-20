package com.jemari.escrow;

import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.project.Project;
import com.jemari.project.ProjectStatus;
import jakarta.persistence.EntityExistsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class DefaultEscrowService implements EscrowService {

    private static final BigDecimal DP_PERCENTAGE = new BigDecimal("0.50");

    private final EscrowRepository escrowRepository;

    public DefaultEscrowService(EscrowRepository escrowRepository) {
        this.escrowRepository = escrowRepository;
    }

    @Override
    @Transactional
    public EscrowTransaction payDp(Project project) {
        if (project.getStatus() != ProjectStatus.MENUNGGU_PEMBAYARAN) {
            throw new IllegalStateException(
                    "Project harus berstatus MENUNGGU_PEMBAYARAN untuk membayar DP. Status saat ini: "
                            + project.getStatus());
        }

        if (escrowRepository.findByProjectId(project.getId()).isPresent()) {
            throw new EntityExistsException(
                    "Project ini sudah memiliki escrow transaction sebelumnya");
        }

        BigDecimal totalAmount = project.getPrice();
        BigDecimal dpAmount = totalAmount.multiply(DP_PERCENTAGE).setScale(2, RoundingMode.HALF_UP);

        EscrowTransaction escrow = new EscrowTransaction(project, totalAmount, dpAmount);
        escrow = escrowRepository.save(escrow);

        project.setStatus(ProjectStatus.BERJALAN);
        // project di-save oleh caller (ProjectRepository dikelola lewat ProjectService),
        // Spring @Transactional akan flush perubahan ini di akhir transaksi (dirty checking)
        // selama project adalah managed entity dalam sesi Hibernate yang sama.

        return escrow;
    }

    @Override
    @Transactional(readOnly = true)
    public EscrowTransaction getById(Long escrowId) {
        return escrowRepository.findById(escrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Escrow transaction tidak ditemukan"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EscrowTransaction> getByUmkmProfileId(Long umkmProfileId) {
        return escrowRepository.findByProject_UmkmProfile_Id(umkmProfileId);
    }

    @Override
    @Transactional
    public EscrowTransaction cancel(Long escrowId) {
        EscrowTransaction escrow = getById(escrowId);

        if (escrow.getStatus() != EscrowStatus.DITAHAN) {
            throw new IllegalStateException(
                    "Hanya escrow berstatus DITAHAN yang bisa dibatalkan. Status saat ini: "
                            + escrow.getStatus());
        }

        escrow.setStatus(EscrowStatus.DIBATALKAN);
        escrow.getProject().setStatus(ProjectStatus.MENUNGGU_PEMBAYARAN);

        return escrowRepository.save(escrow);
    }

    @Override
    @Transactional
    public EscrowTransaction releaseSecondPayment(Long escrowId) {
        EscrowTransaction escrow = getById(escrowId);

        if (escrow.getStatus() != EscrowStatus.DITAHAN) {
            throw new IllegalStateException(
                    "Hanya escrow berstatus DITAHAN yang bisa dilepas. Status saat ini: "
                            + escrow.getStatus());
        }

        escrow.setStatus(EscrowStatus.DILEPAS);
        escrow.setReleasedAt(java.time.LocalDateTime.now());
        escrow.getProject().setStatus(ProjectStatus.SELESAI);

        return escrowRepository.save(escrow);
    }
}
