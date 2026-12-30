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
import java.util.Optional;
import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Uji {@link WorkApprovalService} tanpa Mockito.
 *
 * <p>Semua dependency disimulasikan dengan fake in-memory sederhana.
 */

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
    private static final Long OTHER_USER_ID = 99L;

    /* Fake ProjectService */
    private static class FakeProjectService implements ProjectService {
        Project project;
        RuntimeException exceptionToThrow;
        @Override public Project getById(Long projectId) {
            if (exceptionToThrow != null) throw exceptionToThrow;
            return project;
        }
        @Override public Project createProjectFromCatalog(com.jemari.umkm.UmkmProfile u, com.jemari.servicepackage.entity.ServicePackage s, String n) { return null; }
        @Override public Project createFromApplication(com.jemari.application.Application a) { return null; }
        @Override public java.util.List<Project> getByUmkmProfileId(Long id) { return java.util.List.of(); }
        @Override public java.util.List<Project> getByFreelancerId(Long id) { return java.util.List.of(); }
        @Override public Project updateNotes(Long id, String n) { return null; }
        @Override public Project cancel(Long id) { return null; }
        @Override public boolean isStatus(Long id, ProjectStatus s) { return false; }
        @Override public Project updateStatus(Long id, ProjectStatus s) { return null; }
    }

    /* Fake EscrowService */
    private static class FakeEscrowService implements EscrowService {
        List<EscrowTransaction> escrows = List.of();
        RuntimeException getByUmkmProfileIdException;
        RuntimeException releaseSecondPaymentException;
        Long lastReleasedEscrowId;
        boolean releaseSecondPaymentCalled;
        @Override public com.jemari.escrow.EscrowTransaction payDp(Project p) { return null; }
        @Override public com.jemari.escrow.EscrowTransaction getById(Long id) { return null; }
        @Override public List<EscrowTransaction> getByUmkmProfileId(Long id) {
            if (getByUmkmProfileIdException != null) throw getByUmkmProfileIdException;
            return escrows;
        }
        @Override public com.jemari.escrow.EscrowTransaction cancel(Long id) { return null; }
        @Override public com.jemari.escrow.EscrowTransaction releaseSecondPayment(Long id) {
            releaseSecondPaymentCalled = true;
            lastReleasedEscrowId = id;
            if (releaseSecondPaymentException != null) throw releaseSecondPaymentException;
            return null;
        }
    }
    /* Fake WorkResultFileService */
    private static class FakeWorkResultFileService {
        List<WorkResultFile> files = List.of();
        RuntimeException exceptionToThrow;
        public List<WorkResultFile> getFiles(Long projectId, Long userId) {
            if (exceptionToThrow != null) throw exceptionToThrow;
            return files;
        }
    }
    /* Fake WorkApprovalRepository */
    private static class FakeWorkApprovalRepositoryImpl implements WorkApprovalRepository {
        WorkApproval saved;
        RuntimeException exceptionToThrow;
        @Override public WorkApproval save(WorkApproval w) {
            if (exceptionToThrow != null) throw exceptionToThrow;
            saved = w; return w;
        }
        @Override public Optional<WorkApproval> findByProjectId(Long id) { return Optional.empty(); }
        @Override public boolean existsByProjectId(Long id) { return false; }
        @Override public List<WorkApproval> findByProjectIdIn(Collection<Long> ids) { return List.of(); }
        @Override public Optional<WorkApproval> findById(Long id) { return Optional.empty(); }
        @Override public boolean existsById(Long id) { return false; }
        @Override public List<WorkApproval> findAll() { return List.of(); }
        @Override public List<WorkApproval> findAllById(Iterable<Long> ids) { return List.of(); }
        @Override public long count() { return 0; }
        @Override public void deleteById(Long id) {}
        @Override public void delete(WorkApproval e) {}
        @Override public void deleteAllById(Iterable<? extends Long> ids) {}
        @Override public void deleteAll(Iterable<? extends WorkApproval> es) {}
        @Override public void deleteAll() {}
        @Override public <S extends WorkApproval> List<S> saveAll(Iterable<S> es) { return List.of(); }
        @Override public void flush() {}
        @Override public <S extends WorkApproval> S saveAndFlush(S e) { return e; }
        @Override public <S extends WorkApproval> List<S> saveAllAndFlush(Iterable<S> es) { return List.of(); }
        @Override public void deleteAllInBatch(Iterable<WorkApproval> es) {}
        @Override public void deleteAllByIdInBatch(Iterable<Long> ids) {}
        @Override public void deleteAllInBatch() {}
        @Override public WorkApproval getOne(Long id) { return null; }
        @Override public WorkApproval getById(Long id) { return null; }
        @Override public WorkApproval getReferenceById(Long id) { return null; }
        @Override public <S extends WorkApproval> Optional<S> findOne(org.springframework.data.domain.Example<S> e) { return Optional.empty(); }
        @Override public <S extends WorkApproval> List<S> findAll(org.springframework.data.domain.Example<S> e) { return List.of(); }
        @Override public <S extends WorkApproval> List<S> findAll(org.springframework.data.domain.Example<S> e, org.springframework.data.domain.Sort s) { return List.of(); }
        @Override public <S extends WorkApproval> long count(org.springframework.data.domain.Example<S> e) { return 0; }
        @Override public <S extends WorkApproval> boolean exists(org.springframework.data.domain.Example<S> e) { return false; }
        @Override public <S extends WorkApproval, R> R findBy(org.springframework.data.domain.Example<S> e, java.util.function.Function<org.springframework.data.repository.query.FluentQuery.FetchableFluentQuery<S>, R> q) { return null; }
        @Override public List<WorkApproval> findAll(org.springframework.data.domain.Sort s) { return List.of(); }
        @Override public org.springframework.data.domain.Page<WorkApproval> findAll(org.springframework.data.domain.Pageable p) { return null; }
        @Override public <S extends WorkApproval> org.springframework.data.domain.Page<S> findAll(org.springframework.data.domain.Example<S> e, org.springframework.data.domain.Pageable p) { return null; }
    }
    /* Fake DeliverableApprovalPort */
    private static class FakeDeliverableApprovalPort implements DeliverableApprovalPort {
        boolean approveAllCalled;
        Long lastProjectId;
        RuntimeException exceptionToThrow;
        @Override public void approveAll(Long projectId) {
            if (exceptionToThrow != null) throw exceptionToThrow;
            approveAllCalled = true;
            lastProjectId = projectId;
        }
    }

    /* Fake NotifierPort */
    private static class FakeNotifierPort implements NotifierPort {
        boolean notifyCalled;
        Long lastUserId;
        String lastType;
        Long lastRefId;
        RuntimeException exceptionToThrow;
        @Override public void notify(Long userId, String type, Long refId) {
            notifyCalled = true;
            lastUserId = userId;
            lastType = type;
            lastRefId = refId;
            if (exceptionToThrow != null) throw exceptionToThrow;
        }
    }
    /* Helper methods */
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
                FREELANCER_ID, "Desain UI", "Desain", "Deskripsi",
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

    private EscrowTransaction createEscrow(Long id, Project project, BigDecimal totalAmount,
            EscrowStatus status) {
        EscrowTransaction escrow = new EscrowTransaction(project, totalAmount,
                totalAmount.divide(BigDecimal.valueOf(2)));
        setId(escrow, id);
        escrow.setStatus(status);
        return escrow;
    }

    private WorkApprovalService buildService(
            FakeProjectService projectService,
            FakeWorkResultFileService fakeWrf,
            FakeEscrowService escrowService,
            FakeWorkApprovalRepositoryImpl workApprovalRepository,
            FakeDeliverableApprovalPort deliverableApprovalPort,
            FakeNotifierPort notifierPort) throws Exception {
        StubWorkResultFileService workResultFileService = new StubWorkResultFileService(fakeWrf);
        return new WorkApprovalService(
                workApprovalRepository, projectService, escrowService,
                workResultFileService, deliverableApprovalPort, notifierPort);
    }

    private static class StubWorkResultFileService extends WorkResultFileService {
        private final FakeWorkResultFileService fake;
        StubWorkResultFileService(FakeWorkResultFileService fake) throws Exception {
            super(null, null);
            this.fake = fake;
        }
        @Override
        public List<WorkResultFile> getFiles(Long projectId, Long userId) {
            return fake.getFiles(projectId, userId);
        }
    }
    @Test
    @DisplayName("approve sukses: amountReleased = total escrow, approveAll, releaseSecondPayment dan notify dipanggil")
    void approve_Success_ReleasesEscrowAndNotifiesFreelancer() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        fakeWrf.files = List.of(new WorkResultFile());

        FakeEscrowService escrowService = new FakeEscrowService();
        EscrowTransaction escrow = createEscrow(ESCROW_ID, project, TOTAL_AMOUNT, EscrowStatus.DITAHAN);
        escrowService.escrows = List.of(escrow);

        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        WorkApprovalResponse response = svc.approve(PROJECT_ID, UMKM_USER_ID, "catatan");

        assertNotNull(response);
        assertEquals(PROJECT_ID, response.getProjectId());
        assertEquals("SELESAI", response.getStatus());
        assertEquals(TOTAL_AMOUNT, response.getAmountReleased());

        assertNotNull(repo.saved);
        assertEquals(TOTAL_AMOUNT, repo.saved.getAmountReleased());
        assertEquals(PROJECT_ID, repo.saved.getProjectId());
        assertEquals(UMKM_USER_ID, repo.saved.getApprovedByUserId());
        assertEquals("catatan", repo.saved.getNote());

        assertEquals(true, deliverable.approveAllCalled);
        assertEquals(PROJECT_ID, deliverable.lastProjectId);

        assertEquals(true, escrowService.releaseSecondPaymentCalled);
        assertEquals(ESCROW_ID, escrowService.lastReleasedEscrowId);

        assertEquals(true, notifier.notifyCalled);
        assertEquals(FREELANCER_ID, notifier.lastUserId);
        assertEquals(NOTIFICATION_TYPE, notifier.lastType);
        assertEquals(PROJECT_ID, notifier.lastRefId);
    }
    @Test
    @DisplayName("approve 403 bila user bukan pemilik proyek")
    void approve_NonOwner_ThrowsAccessDenied() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        FakeEscrowService escrowService = new FakeEscrowService();
        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        assertThrows(AccessDeniedException.class,
                () -> svc.approve(PROJECT_ID, OTHER_USER_ID, null));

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
    void approve_ProjectNotFound_ThrowsResourceNotFoundException() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        projectService.exceptionToThrow = new ResourceNotFoundException("Proyek tidak ditemukan");

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        FakeEscrowService escrowService = new FakeEscrowService();
        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> svc.approve(PROJECT_ID, UMKM_USER_ID, null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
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
    void approve_ProjectWaitingPayment_ThrowsBadRequest() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.MENUNGGU_PEMBAYARAN);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        FakeEscrowService escrowService = new FakeEscrowService();
        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        AppException ex = assertThrows(AppException.class,
                () -> svc.approve(PROJECT_ID, UMKM_USER_ID, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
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
    void approve_ProjectAlreadyCompleted_ThrowsConflict() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.SELESAI);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        FakeEscrowService escrowService = new FakeEscrowService();
        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        AppException ex = assertThrows(AppException.class,
                () -> svc.approve(PROJECT_ID, UMKM_USER_ID, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }
    @Test
    @DisplayName("approve 400 bila tidak ada work result file")
    void approve_NoWorkResultFile_ThrowsBadRequest() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        fakeWrf.files = List.of();
        FakeEscrowService escrowService = new FakeEscrowService();
        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        AppException ex = assertThrows(AppException.class,
                () -> svc.approve(PROJECT_ID, UMKM_USER_ID, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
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
    void approve_EscrowNotFound_ThrowsBadRequest() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        fakeWrf.files = List.of(new WorkResultFile());

        FakeEscrowService escrowService = new FakeEscrowService();
        escrowService.escrows = List.of();

        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        AppException ex = assertThrows(AppException.class,
                () -> svc.approve(PROJECT_ID, UMKM_USER_ID, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
    @Test
    @DisplayName("approve 400 bila escrow bukan berstatus DITAHAN")
    void approve_EscrowNotHeld_ThrowsBadRequest() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        fakeWrf.files = List.of(new WorkResultFile());

        FakeEscrowService escrowService = new FakeEscrowService();
        EscrowTransaction released = createEscrow(ESCROW_ID + 1, project,
                TOTAL_AMOUNT, EscrowStatus.DILEPAS);
        escrowService.escrows = List.of(released);

        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        AppException ex = assertThrows(AppException.class,
                () -> svc.approve(PROJECT_ID, UMKM_USER_ID, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
    @Test
    @DisplayName("approve meneruskan exception saat releaseSecondPayment gagal")
    void approve_EscrowReleaseFailure_PropagatesException() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        fakeWrf.files = List.of(new WorkResultFile());

        FakeEscrowService escrowService = new FakeEscrowService();
        EscrowTransaction escrow = createEscrow(ESCROW_ID, project,
                TOTAL_AMOUNT, EscrowStatus.DITAHAN);
        escrowService.escrows = List.of(escrow);
        escrowService.releaseSecondPaymentException = new RuntimeException("Gagal melepas pembayaran");

        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> svc.approve(PROJECT_ID, UMKM_USER_ID, "catatan"));
        assertEquals("Gagal melepas pembayaran", ex.getMessage());

        assertEquals(true, deliverable.approveAllCalled);
        assertEquals(true, escrowService.releaseSecondPaymentCalled);
        assertEquals(false, notifier.notifyCalled);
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
    void approve_NotifyFailure_StillSucceeds() throws Exception {
        FakeProjectService projectService = new FakeProjectService();
        Project project = createProject(PROJECT_ID, ProjectStatus.BERJALAN);
        projectService.project = project;

        FakeWorkResultFileService fakeWrf = new FakeWorkResultFileService();
        fakeWrf.files = List.of(new WorkResultFile());

        FakeEscrowService escrowService = new FakeEscrowService();
        EscrowTransaction escrow = createEscrow(ESCROW_ID, project,
                TOTAL_AMOUNT, EscrowStatus.DITAHAN);
        escrowService.escrows = List.of(escrow);

        FakeWorkApprovalRepositoryImpl repo = new FakeWorkApprovalRepositoryImpl();
        FakeDeliverableApprovalPort deliverable = new FakeDeliverableApprovalPort();
        FakeNotifierPort notifier = new FakeNotifierPort();
        notifier.exceptionToThrow = new RuntimeException("Notifier gagal");

        WorkApprovalService svc = buildService(projectService, fakeWrf, escrowService,
                repo, deliverable, notifier);
        WorkApprovalResponse response = svc.approve(PROJECT_ID, UMKM_USER_ID, "catatan");

        assertNotNull(response);
        assertEquals("SELESAI", response.getStatus());
        assertEquals(TOTAL_AMOUNT, response.getAmountReleased());

        assertEquals(true, notifier.notifyCalled);
        assertEquals(true, deliverable.approveAllCalled);
        assertEquals(true, escrowService.releaseSecondPaymentCalled);
        assertNotNull(repo.saved);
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