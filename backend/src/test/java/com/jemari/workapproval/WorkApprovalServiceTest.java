package com.jemari.workapproval;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.escrow.EscrowService;
import com.jemari.escrow.EscrowStatus;
import com.jemari.escrow.EscrowTransaction;
import com.jemari.project.Project;
import com.jemari.project.ProjectService;
import com.jemari.project.ProjectStatus;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.umkm.UmkmProfile;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.workapproval.dto.WorkApprovalResponse;
import com.jemari.workapproval.entity.WorkApproval;
import com.jemari.workapproval.port.DeliverableApprovalPort;
import com.jemari.workapproval.port.NotifierPort;
import com.jemari.workapproval.repository.WorkApprovalRepository;
import com.jemari.workapproval.service.WorkApprovalService;
import com.jemari.workresult.entity.WorkResultFile;
import com.jemari.workresult.service.WorkResultFileService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit test WorkApprovalService (PBI-24 / JRI-37 Tahap 3).
 *
 * <p>Kasus sukses divalidasi sampai ke semua dependency yang diwajibkan:
 * amountReleased == escrow.getTotalAmount() (BigDecimal), approveAll(projectId),
 * releaseSecondPayment(escrow.getId()) dan notify(freelancer, ...).
 * Kasus negatif memverifikasi status AppException dan bahwa alur berhenti
 * sebelum dependency berikutnya dipanggil.
 *
 * <p>Kasus releaseSecondPayment gagal hanya memverifikasi exception diteruskan;
 * efek rollback transaksi dikelola Spring, unit test tidak bisa memverifikasinya di DB.
 */
@ExtendWith(MockitoExtension.class)
class WorkApprovalServiceTest {

    private static final Long PROJECT_ID = 1L;
    private static final Long UMKM_USER_ID = 10L;
    private static final Long UMKM_PROFILE_ID = 100L;
    private static final Long FREELANCER_ID = 20L;
    private static final Long ESCROW_ID = 500L;
    private static final BigDecimal TOTAL_AMOUNT = new BigDecimal("1500000.00");
    private static final String NOTIFICATION_TYPE = "WORK_APPROVAL_SUCCESS";

    @Mock
    private WorkApprovalRepository workApprovalRepository;

    @Mock
    private ProjectService projectService;

    @Mock
    private EscrowService escrowService;

    @Mock
    private WorkResultFileService workResultFileService;

    @Mock
    private DeliverableApprovalPort deliverableApprovalPort;

    @Mock
    private NotifierPort notifierPort;

    @InjectMocks
    private WorkApprovalService workApprovalService;

    @Test
    @DisplayName("approve sukses: amountReleased = total escrow, approveAll, releaseSecondPayment dan notify dipanggil")
    void approve_Success_ReleasesEscrowAndNotifiesFreelancer() {
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        EscrowTransaction escrow = createEscrow(ESCROW_ID, project, TOTAL_AMOUNT, EscrowStatus.DITAHAN);

        when(projectService.getById(PROJECT_ID)).thenReturn(project);
        when(workResultFileService.getFiles(PROJECT_ID, UMKM_USER_ID))
                .thenReturn(List.of(new WorkResultFile()));
        when(escrowService.getByUmkmProfileId(UMKM_PROFILE_ID)).thenReturn(List.of(escrow));
        when(workApprovalRepository.save(any(WorkApproval.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WorkApprovalResponse response = workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, "catatan");

        assertThat(response).isNotNull();
        assertThat(response.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(response.getStatus()).isEqualTo("SELESAI");
        assertThat(response.getAmountReleased()).isInstanceOf(BigDecimal.class);
        assertThat(response.getAmountReleased()).isEqualTo(escrow.getTotalAmount());
        assertThat(response.getApprovedAt()).isNotNull();

        ArgumentCaptor<WorkApproval> savedCaptor = ArgumentCaptor.forClass(WorkApproval.class);
        verify(workApprovalRepository).save(savedCaptor.capture());
        assertThat(savedCaptor.getValue().getAmountReleased()).isEqualTo(escrow.getTotalAmount());
        assertThat(savedCaptor.getValue().getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(savedCaptor.getValue().getApprovedByUserId()).isEqualTo(UMKM_USER_ID);
        assertThat(savedCaptor.getValue().getNote()).isEqualTo("catatan");

        verify(deliverableApprovalPort).approveAll(PROJECT_ID);
        verify(escrowService).releaseSecondPayment(ESCROW_ID);
        verify(notifierPort).notify(FREELANCER_ID, NOTIFICATION_TYPE, PROJECT_ID);
    }

    @Test
    @DisplayName("approve 403 bila user bukan pemilik proyek")
    void approve_NonOwner_ThrowsAccessDenied() {
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        when(projectService.getById(PROJECT_ID)).thenReturn(project);

        assertThatThrownBy(() -> workApprovalService.approve(PROJECT_ID, 99L, null))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(
                workResultFileService,
                escrowService,
                workApprovalRepository,
                deliverableApprovalPort,
                notifierPort);
    }

    @Test
    @DisplayName("approve 404 bila proyek tidak ditemukan")
    void approve_ProjectNotFound_ThrowsResourceNotFoundException() {
        when(projectService.getById(PROJECT_ID))
                .thenThrow(new ResourceNotFoundException("Proyek tidak ditemukan"));

        assertThatThrownBy(() -> workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("tidak ditemukan");

        verifyNoInteractions(
                workResultFileService,
                escrowService,
                workApprovalRepository,
                deliverableApprovalPort,
                notifierPort);
    }

    @Test
    @DisplayName("approve 400 bila status proyek MENUNGGU_PEMBAYARAN")
    void approve_ProjectWaitingPayment_ThrowsBadRequest() {
        Project project = createProject(PROJECT_ID, ProjectStatus.MENUNGGU_PEMBAYARAN);
        when(projectService.getById(PROJECT_ID)).thenReturn(project);

        assertThatThrownBy(() -> workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, null))
                .isInstanceOf(AppException.class)
                .matches(ex -> ((AppException) ex).getStatus() == HttpStatus.BAD_REQUEST)
                .hasMessageContaining("BERJALAN");

        verify(workResultFileService, never()).getFiles(anyLong(), anyLong());
        verify(escrowService, never()).getByUmkmProfileId(anyLong());
    }

    @Test
    @DisplayName("approve 409 bila status proyek SELESAI")
    void approve_ProjectAlreadyCompleted_ThrowsConflict() {
        Project project = createProject(PROJECT_ID, ProjectStatus.SELESAI);
        when(projectService.getById(PROJECT_ID)).thenReturn(project);

        assertThatThrownBy(() -> workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, null))
                .isInstanceOf(AppException.class)
                .matches(ex -> ((AppException) ex).getStatus() == HttpStatus.CONFLICT)
                .hasMessageContaining("SELESAI");

        verify(workResultFileService, never()).getFiles(anyLong(), anyLong());
    }

    @Test
    @DisplayName("approve 400 bila tidak ada work result file")
    void approve_NoWorkResultFile_ThrowsBadRequest() {
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        when(projectService.getById(PROJECT_ID)).thenReturn(project);
        when(workResultFileService.getFiles(PROJECT_ID, UMKM_USER_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, null))
                .isInstanceOf(AppException.class)
                .matches(ex -> ((AppException) ex).getStatus() == HttpStatus.BAD_REQUEST)
                .hasMessageContaining("work result file");

        verify(escrowService, never()).getByUmkmProfileId(anyLong());
        verify(workApprovalRepository, never()).save(any(WorkApproval.class));
    }

    @Test
    @DisplayName("approve 400 bila escrow proyek tidak ditemukan")
    void approve_EscrowNotFound_ThrowsBadRequest() {
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        when(projectService.getById(PROJECT_ID)).thenReturn(project);
        when(workResultFileService.getFiles(PROJECT_ID, UMKM_USER_ID))
                .thenReturn(List.of(new WorkResultFile()));
        when(escrowService.getByUmkmProfileId(UMKM_PROFILE_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, null))
                .isInstanceOf(AppException.class)
                .matches(ex -> ((AppException) ex).getStatus() == HttpStatus.BAD_REQUEST)
                .hasMessageContaining("Tidak ada escrow");

        verify(workApprovalRepository, never()).save(any(WorkApproval.class));
        verify(deliverableApprovalPort, never()).approveAll(anyLong());
        verify(escrowService, never()).releaseSecondPayment(anyLong());
        verify(notifierPort, never()).notify(anyLong(), anyString(), anyLong());
    }

    @Test
    @DisplayName("approve 400 bila escrow bukan berstatus DITAHAN")
    void approve_EscrowNotHeld_ThrowsBadRequest() {
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        EscrowTransaction released = createEscrow(ESCROW_ID + 1, project, TOTAL_AMOUNT, EscrowStatus.DILEPAS);

        when(projectService.getById(PROJECT_ID)).thenReturn(project);
        when(workResultFileService.getFiles(PROJECT_ID, UMKM_USER_ID))
                .thenReturn(List.of(new WorkResultFile()));
        when(escrowService.getByUmkmProfileId(UMKM_PROFILE_ID)).thenReturn(List.of(released));

        assertThatThrownBy(() -> workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, null))
                .isInstanceOf(AppException.class)
                .matches(ex -> ((AppException) ex).getStatus() == HttpStatus.BAD_REQUEST)
                .hasMessageContaining("DITAHAN");

        verify(workApprovalRepository, never()).save(any(WorkApproval.class));
        verify(escrowService, never()).releaseSecondPayment(anyLong());
    }

    @Test
    @DisplayName("approve meneruskan exception saat releaseSecondPayment gagal")
    void approve_EscrowReleaseFailure_PropagatesException() {
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        EscrowTransaction escrow = createEscrow(ESCROW_ID, project, TOTAL_AMOUNT, EscrowStatus.DITAHAN);

        when(projectService.getById(PROJECT_ID)).thenReturn(project);
        when(workResultFileService.getFiles(PROJECT_ID, UMKM_USER_ID))
                .thenReturn(List.of(new WorkResultFile()));
        when(escrowService.getByUmkmProfileId(UMKM_PROFILE_ID)).thenReturn(List.of(escrow));
        when(workApprovalRepository.save(any(WorkApproval.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new RuntimeException("Gagal melepas pembayaran"))
                .when(escrowService).releaseSecondPayment(ESCROW_ID);

        assertThatThrownBy(() -> workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, "catatan"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Gagal melepas pembayaran");

        verify(deliverableApprovalPort).approveAll(PROJECT_ID);
        verify(escrowService).releaseSecondPayment(ESCROW_ID);
        verify(notifierPort, never()).notify(anyLong(), anyString(), anyLong());
    }

    @Test
    @DisplayName("approve tetap sukses bila notifier gagal")
    void approve_NotifyFailure_StillSucceeds() {
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        EscrowTransaction escrow = createEscrow(ESCROW_ID, project, TOTAL_AMOUNT, EscrowStatus.DITAHAN);

        when(projectService.getById(PROJECT_ID)).thenReturn(project);
        when(workResultFileService.getFiles(PROJECT_ID, UMKM_USER_ID))
                .thenReturn(List.of(new WorkResultFile()));
        when(escrowService.getByUmkmProfileId(UMKM_PROFILE_ID)).thenReturn(List.of(escrow));
        when(workApprovalRepository.save(any(WorkApproval.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new RuntimeException("Notifier gagal"))
                .when(notifierPort).notify(anyLong(), anyString(), anyLong());

        WorkApprovalResponse response = workApprovalService.approve(PROJECT_ID, UMKM_USER_ID, "catatan");

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo("SELESAI");
        assertThat(response.getAmountReleased()).isEqualTo(escrow.getTotalAmount());

        verify(notifierPort).notify(FREELANCER_ID, NOTIFICATION_TYPE, PROJECT_ID);
        verify(deliverableApprovalPort).approveAll(PROJECT_ID);
        verify(escrowService).releaseSecondPayment(ESCROW_ID);
        verify(workApprovalRepository).save(any(WorkApproval.class));
    }

    private Project createProject(Long id, ProjectStatus status) {
        User umkmUser = new User();
        umkmUser.setId(UMKM_USER_ID);
        umkmUser.setEmail("umkm10@jemari.com");
        umkmUser.setPasswordHash("encoded");
        umkmUser.setRole(Role.UMKM);
        umkmUser.setActive(true);

        UmkmProfile umkmProfile = new UmkmProfile();
        setId(umkmProfile, UMKM_PROFILE_ID);
        umkmProfile.setUser(umkmUser);
        umkmProfile.setBusinessName("UMKM Test");
        umkmProfile.setCategory("Desain");

        ServicePackage servicePackage = new ServicePackage(
                FREELANCER_ID,
                "Desain UI",
                "Desain",
                "Deskripsi",
                new BigDecimal("1000000.00"));

        Project project = new Project(umkmProfile, servicePackage, TOTAL_AMOUNT, "notes");
        setId(project, id);
        project.setStatus(status);
        return project;
    }

    private static void setId(Object entity, Long id) {
        try {
            Field field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Gagal meng-set id entity", e);
        }
    }

    private EscrowTransaction createEscrow(Long id, Project project, BigDecimal totalAmount, EscrowStatus status) {
        EscrowTransaction escrow =
                new EscrowTransaction(project, totalAmount, totalAmount.divide(BigDecimal.valueOf(2)));
        setId(escrow, id);
        escrow.setStatus(status);
        return escrow;
    }
}