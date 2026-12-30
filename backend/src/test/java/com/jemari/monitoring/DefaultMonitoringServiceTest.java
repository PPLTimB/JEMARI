package com.jemari.monitoring;

import com.jemari.application.Application;
import com.jemari.application.ApplicationRepository;
import com.jemari.application.ApplicationStatus;
import com.jemari.common.exception.AppException;
import com.jemari.monitoring.dto.MonitoringItemResponse;
import com.jemari.monitoring.dto.MonitoringItemType;
import com.jemari.monitoring.dto.MonitoringListResponse;
import com.jemari.monitoring.dto.MonitoringStatus;
import com.jemari.monitoring.dto.MonitoringSummaryResponse;
import com.jemari.monitoring.service.DefaultMonitoringService;
import com.jemari.project.Project;
import com.jemari.project.ProjectRepository;
import com.jemari.project.ProjectStatus;
import com.jemari.request.RequestRepository;
import com.jemari.request.RequestStatus;
import com.jemari.request.ServiceRequest;
import com.jemari.review.repository.ProjectReviewRepository;
import com.jemari.revision.repository.RevisionRequestRepository;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.umkm.UmkmProfile;
import com.jemari.umkm.UmkmProfileRepository;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.workapproval.entity.WorkApproval;
import com.jemari.workapproval.repository.WorkApprovalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DefaultMonitoringServiceTest {

    @Mock
    private UmkmProfileRepository umkmProfileRepository;

    @Mock
    private RequestRepository requestRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private WorkApprovalRepository workApprovalRepository;

    @Mock
    private RevisionRequestRepository revisionRequestRepository;

    @Mock
    private ProjectReviewRepository projectReviewRepository;

    @InjectMocks
    private DefaultMonitoringService monitoringService;

    private UmkmProfile umkmA;

    @BeforeEach
    void setUp() {
        User userA = new User();
        userA.setEmail("umkm.a@jemari.com");
        userA.setRole(Role.UMKM);
        setField(userA, "id", 1L);

        umkmA = new UmkmProfile();
        umkmA.setUser(userA);
        umkmA.setBusinessName("Bakso Jaya");
        umkmA.setCategory("Kuliner");
        setField(umkmA, "id", 10L);
    }

    @Test
    @DisplayName("UMKM dengan 0 request dan 0 proyek mengembalikan seluruh counter 0 tanpa query IN ()")
    void emptyAccount_ReturnsZeroSummaryAndEmptyListWithoutInQueries() {
        when(umkmProfileRepository.findByUserEmail("umkm.a@jemari.com")).thenReturn(Optional.of(umkmA));
        when(requestRepository.findByUmkmProfileIdOrderByUpdatedAtDesc(10L)).thenReturn(Collections.emptyList());
        when(projectRepository.findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(10L)).thenReturn(Collections.emptyList());

        MonitoringSummaryResponse summary = monitoringService.getSummary("umkm.a@jemari.com");
        MonitoringListResponse list = monitoringService.getMonitoringItems("umkm.a@jemari.com", "ALL", "ALL", null, "updated_desc");

        assertEquals(0L, summary.getTotalItems());
        assertEquals(0L, summary.getTotalRequests());
        assertEquals(0L, summary.getTotalProjects());
        assertEquals(0L, summary.getTotalApplicants());
        assertEquals(0L, summary.getApprovedWorkProjects());
        assertTrue(list.getItems().isEmpty());
        assertEquals(0, list.getTotalItems());
        assertEquals(0, list.getTotalUnfiltered());

        verify(applicationRepository, never()).countByRequestIdsGroupByStatus(anyCollection());
        verify(workApprovalRepository, never()).findByProjectIdIn(anyCollection());
        verify(revisionRequestRepository, never()).countActiveByOrderIds(anyCollection());
        verify(projectReviewRepository, never()).findReviewedProjectIds(anyCollection());
    }

    @Test
    @DisplayName("Isolasi kepemilikan: hanya query data milik umkmProfileId yang sedang login; profil tidak ditemukan -> 404")
    void ownershipIsolation_OnlyQueriesCurrentUmkmAndRejectsMissingProfile() {
        when(umkmProfileRepository.findByUserEmail("missing@jemari.com")).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class,
                () -> monitoringService.getSummary("missing@jemari.com"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());

        when(umkmProfileRepository.findByUserEmail("umkm.a@jemari.com")).thenReturn(Optional.of(umkmA));
        when(requestRepository.findByUmkmProfileIdOrderByUpdatedAtDesc(10L)).thenReturn(Collections.emptyList());
        when(projectRepository.findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(10L)).thenReturn(Collections.emptyList());

        monitoringService.getMonitoringItems("umkm.a@jemari.com", "ALL", "ALL", null, "updated_desc");

        verify(requestRepository).findByUmkmProfileIdOrderByUpdatedAtDesc(10L);
        verify(projectRepository).findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(10L);
        verifyNoMoreInteractions(requestRepository, projectRepository);
    }

    @Test
    @DisplayName("Akurasi perhitungan pelamar: 0 pelamar dan campuran PENDING, ACCEPTED, REJECTED, WITHDRAWN")
    void applicantCounting_ExcludesWithdrawnFromTotalApplicants() {
        ServiceRequest reqZero = createRequest(100L, "Foto Menu", "Fotografi", RequestStatus.OPEN,
                LocalDate.now().plusDays(5), true, LocalDateTime.now().minusHours(2));
        ServiceRequest reqMixed = createRequest(101L, "Desain Logo", "Desain", RequestStatus.IN_PROGRESS,
                LocalDate.now().plusDays(3), true, LocalDateTime.now().minusHours(1));

        when(umkmProfileRepository.findByUserEmail("umkm.a@jemari.com")).thenReturn(Optional.of(umkmA));
        when(requestRepository.findByUmkmProfileIdOrderByUpdatedAtDesc(10L)).thenReturn(List.of(reqMixed, reqZero));
        when(projectRepository.findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(10L)).thenReturn(Collections.emptyList());
        when(applicationRepository.countByRequestIdsGroupByStatus(List.of(101L, 100L)))
                .thenReturn(List.of(
                        new Object[]{101L, ApplicationStatus.PENDING, 2L},
                        new Object[]{101L, ApplicationStatus.ACCEPTED, 1L},
                        new Object[]{101L, ApplicationStatus.REJECTED, 3L},
                        new Object[]{101L, ApplicationStatus.WITHDRAWN, 4L}
                ));

        MonitoringSummaryResponse summary = monitoringService.getSummary("umkm.a@jemari.com");
        assertEquals(6L, summary.getTotalApplicants());
        assertEquals(10L, summary.getTotalAllApplicants());
        assertEquals(2L, summary.getPendingApplicants());
        assertEquals(1L, summary.getAcceptedApplicants());
        assertEquals(3L, summary.getRejectedApplicants());
        assertEquals(4L, summary.getWithdrawnApplicants());

        MonitoringListResponse list = monitoringService.getMonitoringItems("umkm.a@jemari.com", "REQUEST", "ALL", null, "updated_desc");
        MonitoringItemResponse mixedItem = list.getItems().stream()
                .filter(i -> i.getId().equals(101L)).findFirst().orElseThrow();
        MonitoringItemResponse zeroItem = list.getItems().stream()
                .filter(i -> i.getId().equals(100L)).findFirst().orElseThrow();

        assertEquals(6L, mixedItem.getTotalApplicants());
        assertEquals(10L, mixedItem.getTotalAllApplicants());
        assertEquals(2L, mixedItem.getPendingApplicants());
        assertEquals(1L, mixedItem.getAcceptedApplicants());
        assertEquals(3L, mixedItem.getRejectedApplicants());
        assertEquals(4L, mixedItem.getWithdrawnApplicants());

        assertEquals(0L, zeroItem.getTotalApplicants());
        assertEquals(0L, zeroItem.getTotalAllApplicants());
    }

    @Test
    @DisplayName("Proyek order langsung (application_id = NULL), relasi request-proyek, dan work approval")
    void projectDirectOrder_LinkageAndWorkApproval() {
        ServiceRequest req = createRequest(101L, "Desain Kemasan", "Desain", RequestStatus.IN_PROGRESS,
                LocalDate.now().plusDays(4), true, LocalDateTime.now().minusHours(3));

        ServicePackage pkg1 = new ServicePackage(5L, "Paket Desain Kemasan", "Desain", "Desc", new BigDecimal("500000"));
        setField(pkg1, "id", 50L);

        Application app = new Application();
        setField(app, "id", 70L);
        app.setServiceRequest(req);

        Project linkedProject = new Project(umkmA, pkg1, new BigDecimal("500000"), "Catatan revisi warna");
        setField(linkedProject, "id", 201L);
        linkedProject.setStatus(ProjectStatus.BERJALAN);
        linkedProject.setApplication(app);
        setField(linkedProject, "createdAt", LocalDateTime.now().minusDays(2));
        setField(linkedProject, "updatedAt", LocalDateTime.now().minusHours(1));

        ServicePackage pkg2 = new ServicePackage(6L, "Paket Foto Produk", "Fotografi", "Desc", new BigDecimal("350000"));
        setField(pkg2, "id", 51L);

        Project directProject = new Project(umkmA, pkg2, new BigDecimal("350000"), "Order katalog langsung");
        setField(directProject, "id", 202L);
        directProject.setStatus(ProjectStatus.SELESAI);
        directProject.setApplication(null);
        setField(directProject, "createdAt", LocalDateTime.now().minusDays(5));
        setField(directProject, "updatedAt", LocalDateTime.now());

        LocalDateTime approvedAt = LocalDateTime.now().minusMinutes(30);
        WorkApproval approval = new WorkApproval(202L, 1L, new BigDecimal("350000"), "Mantap");
        approval.setApprovedAt(approvedAt);

        when(umkmProfileRepository.findByUserEmail("umkm.a@jemari.com")).thenReturn(Optional.of(umkmA));
        when(requestRepository.findByUmkmProfileIdOrderByUpdatedAtDesc(10L)).thenReturn(List.of(req));
        when(projectRepository.findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(10L))
                .thenReturn(List.of(directProject, linkedProject));
        when(applicationRepository.countByRequestIdsGroupByStatus(List.of(101L)))
                .thenReturn(Collections.emptyList());
        when(workApprovalRepository.findByProjectIdIn(List.of(202L, 201L)))
                .thenReturn(List.of(approval));
        when(revisionRequestRepository.countActiveByOrderIds(List.of(202L, 201L)))
                .thenReturn(List.<Object[]>of(new Object[]{201L, 1L}));
        when(projectReviewRepository.findReviewedProjectIds(List.of(202L, 201L)))
                .thenReturn(List.of(202L));

        MonitoringSummaryResponse summary = monitoringService.getSummary("umkm.a@jemari.com");
        assertEquals(3L, summary.getTotalItems());
        assertEquals(2L, summary.getTotalProjects());
        assertEquals(1L, summary.getApprovedWorkProjects());

        MonitoringListResponse list = monitoringService.getMonitoringItems("umkm.a@jemari.com", "ALL", "ALL", null, "updated_desc");
        MonitoringItemResponse reqItem = list.getItems().stream()
                .filter(i -> i.getItemType() == MonitoringItemType.REQUEST).findFirst().orElseThrow();
        MonitoringItemResponse linkedProjItem = list.getItems().stream()
                .filter(i -> i.getItemType() == MonitoringItemType.PROJECT && i.getId().equals(201L)).findFirst().orElseThrow();
        MonitoringItemResponse directProjItem = list.getItems().stream()
                .filter(i -> i.getItemType() == MonitoringItemType.PROJECT && i.getId().equals(202L)).findFirst().orElseThrow();

        assertEquals(201L, reqItem.getLinkedProjectId());
        assertEquals("BERJALAN", reqItem.getLinkedProjectStatus());
        assertEquals("Diproses", reqItem.getLinkedProjectLabel());

        assertEquals(101L, linkedProjItem.getLinkedRequestId());
        assertEquals("Desain Kemasan", linkedProjItem.getLinkedRequestTitle());
        assertEquals(70L, linkedProjItem.getApplicationId());
        assertFalse(linkedProjItem.getHasWorkApproval());
        assertEquals(1, linkedProjItem.getActiveRevisionsCount());
        assertFalse(linkedProjItem.getHasReview());

        assertNull(directProjItem.getApplicationId());
        assertNull(directProjItem.getLinkedRequestId());
        assertTrue(directProjItem.getHasWorkApproval());
        assertEquals(approvedAt, directProjItem.getWorkApprovedAt());
        assertEquals(new BigDecimal("350000"), directProjItem.getWorkApprovalAmountReleased());
        assertTrue(directProjItem.getHasReview());
    }

    @Test
    @DisplayName("Pemetaan seluruh enum RequestStatus dan ProjectStatus ke MonitoringStatus + isActive=false + isOverdue")
    void statusMapping_AllEnumsAndInactiveOverdue() {
        LocalDateTime baseTime = LocalDateTime.now();
        ServiceRequest rOpen = createRequest(1L, "R1", "Cat", RequestStatus.OPEN, LocalDate.now().minusDays(1), false, baseTime);
        ServiceRequest rInProg = createRequest(2L, "R2", "Cat", RequestStatus.IN_PROGRESS, LocalDate.now().plusDays(2), true, baseTime);
        ServiceRequest rComp = createRequest(3L, "R3", "Cat", RequestStatus.COMPLETED, LocalDate.now().minusDays(3), true, baseTime);
        ServiceRequest rClosed = createRequest(4L, "R4", "Cat", RequestStatus.CLOSED, LocalDate.now().minusDays(2), false, baseTime);

        ServicePackage pkg = new ServicePackage(5L, "Paket A", "Cat", "Desc", new BigDecimal("100000"));
        setField(pkg, "id", 10L);

        Project pWait = createProject(11L, pkg, ProjectStatus.MENUNGGU_PEMBAYARAN, baseTime);
        Project pRun = createProject(12L, pkg, ProjectStatus.BERJALAN, baseTime);
        Project pDone = createProject(13L, pkg, ProjectStatus.SELESAI, baseTime);
        Project pCancel = createProject(14L, pkg, ProjectStatus.DIBATALKAN, baseTime);

        when(umkmProfileRepository.findByUserEmail("umkm.a@jemari.com")).thenReturn(Optional.of(umkmA));
        when(requestRepository.findByUmkmProfileIdOrderByUpdatedAtDesc(10L))
                .thenReturn(List.of(rOpen, rInProg, rComp, rClosed));
        when(projectRepository.findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(10L))
                .thenReturn(List.of(pWait, pRun, pDone, pCancel));
        when(applicationRepository.countByRequestIdsGroupByStatus(anyCollection())).thenReturn(Collections.emptyList());
        when(workApprovalRepository.findByProjectIdIn(anyCollection())).thenReturn(Collections.emptyList());
        when(revisionRequestRepository.countActiveByOrderIds(anyCollection())).thenReturn(Collections.emptyList());
        when(projectReviewRepository.findReviewedProjectIds(anyCollection())).thenReturn(Collections.emptyList());

        MonitoringSummaryResponse summary = monitoringService.getSummary("umkm.a@jemari.com");
        assertEquals(8L, summary.getTotalItems());
        assertEquals(2L, summary.getInactiveRequests());
        assertEquals(1L, summary.getDibukaCount());
        assertEquals(2L, summary.getDiprosesCount());
        assertEquals(2L, summary.getSelesaiCount());
        assertEquals(1L, summary.getMenungguPembayaranCount());
        assertEquals(1L, summary.getDitutupCount());
        assertEquals(1L, summary.getDibatalkanCount());

        MonitoringListResponse list = monitoringService.getMonitoringItems("umkm.a@jemari.com", "ALL", "ALL", null, "updated_desc");
        assertEquals(8, list.getItems().size());

        MonitoringItemResponse itemOpen = findItem(list, MonitoringItemType.REQUEST, 1L);
        assertEquals(MonitoringStatus.DIBUKA, itemOpen.getMonitoringStatus());
        assertEquals(1, itemOpen.getProgressStep());
        assertFalse(itemOpen.getIsActive());
        assertTrue(itemOpen.getIsOverdue());

        MonitoringItemResponse itemComp = findItem(list, MonitoringItemType.REQUEST, 3L);
        assertEquals(MonitoringStatus.SELESAI, itemComp.getMonitoringStatus());
        assertEquals(3, itemComp.getProgressStep());
        assertFalse(itemComp.getIsOverdue());

        MonitoringItemResponse itemClosed = findItem(list, MonitoringItemType.REQUEST, 4L);
        assertEquals(MonitoringStatus.DITUTUP, itemClosed.getMonitoringStatus());
        assertNull(itemClosed.getProgressStep());

        MonitoringItemResponse itemWait = findItem(list, MonitoringItemType.PROJECT, 11L);
        assertEquals(MonitoringStatus.MENUNGGU_PEMBAYARAN, itemWait.getMonitoringStatus());
        assertEquals(0, itemWait.getProgressStep());

        MonitoringItemResponse itemRun = findItem(list, MonitoringItemType.PROJECT, 12L);
        assertEquals(MonitoringStatus.DIPROSES, itemRun.getMonitoringStatus());
        assertEquals(2, itemRun.getProgressStep());

        MonitoringItemResponse itemDone = findItem(list, MonitoringItemType.PROJECT, 13L);
        assertEquals(MonitoringStatus.SELESAI, itemDone.getMonitoringStatus());
        assertEquals(3, itemDone.getProgressStep());

        MonitoringItemResponse itemCancel = findItem(list, MonitoringItemType.PROJECT, 14L);
        assertEquals(MonitoringStatus.DIBATALKAN, itemCancel.getMonitoringStatus());
        assertNull(itemCancel.getProgressStep());
    }

    @Test
    @DisplayName("Filter, search case-insensitive, sorting nulls-last, dan validasi parameter invalid -> 400")
    void filterSearchSortAndValidation() {
        LocalDateTime t1 = LocalDateTime.now().minusDays(3);
        LocalDateTime t2 = LocalDateTime.now().minusDays(1);
        LocalDateTime t3 = LocalDateTime.now();

        ServiceRequest r1 = createRequest(1L, "Foto Kue Lebaran", "Fotografi", RequestStatus.OPEN,
                LocalDate.now().plusDays(10), true, t1);
        ServiceRequest r2 = createRequest(2L, "Desain Banner Kopi", "Desain", RequestStatus.OPEN,
                LocalDate.now().plusDays(2), true, t2);

        ServicePackage pkg = new ServicePackage(5L, "Paket Video Promo", "Video", "Desc", new BigDecimal("400000"));
        setField(pkg, "id", 10L);
        Project p1 = createProject(20L, pkg, ProjectStatus.BERJALAN, t3);
        p1.setNotes("Kopi arabika");

        when(umkmProfileRepository.findByUserEmail("umkm.a@jemari.com")).thenReturn(Optional.of(umkmA));
        when(requestRepository.findByUmkmProfileIdOrderByUpdatedAtDesc(10L)).thenReturn(List.of(r2, r1));
        when(projectRepository.findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(10L)).thenReturn(List.of(p1));
        when(applicationRepository.countByRequestIdsGroupByStatus(List.of(2L, 1L)))
                .thenReturn(List.of(
                        new Object[]{1L, ApplicationStatus.PENDING, 5L},
                        new Object[]{2L, ApplicationStatus.PENDING, 1L}
                ));
        when(workApprovalRepository.findByProjectIdIn(List.of(20L))).thenReturn(Collections.emptyList());
        when(revisionRequestRepository.countActiveByOrderIds(List.of(20L))).thenReturn(Collections.emptyList());
        when(projectReviewRepository.findReviewedProjectIds(List.of(20L))).thenReturn(Collections.emptyList());

        // Search "KOPI" matches request r2 ("Desain Banner Kopi") and project p1 (notes: "Kopi arabika")
        MonitoringListResponse searchRes = monitoringService.getMonitoringItems(
                "umkm.a@jemari.com", "ALL", "ALL", "  KOPI ", "updated_desc");
        assertEquals(2, searchRes.getTotalItems());
        assertEquals(3, searchRes.getTotalUnfiltered());

        // Sort deadline_asc: r2 (2 days) -> r1 (10 days) -> p1 (null deadline last)
        MonitoringListResponse deadlineRes = monitoringService.getMonitoringItems(
                "umkm.a@jemari.com", "ALL", "ALL", null, "deadline_asc");
        assertEquals(List.of(2L, 1L, 20L),
                deadlineRes.getItems().stream().map(MonitoringItemResponse::getId).toList());

        // Sort applicants_desc: r1 (5) -> r2 (1) -> p1 (null applicants last)
        MonitoringListResponse applicantsRes = monitoringService.getMonitoringItems(
                "umkm.a@jemari.com", "ALL", "ALL", null, "applicants_desc");
        assertEquals(List.of(1L, 2L, 20L),
                applicantsRes.getItems().stream().map(MonitoringItemResponse::getId).toList());

        // Invalid type / status / sort -> 400
        AppException badType = assertThrows(AppException.class,
                () -> monitoringService.getMonitoringItems("umkm.a@jemari.com", "WRONG", "ALL", null, "updated_desc"));
        assertEquals(HttpStatus.BAD_REQUEST, badType.getStatus());

        AppException badStatus = assertThrows(AppException.class,
                () -> monitoringService.getMonitoringItems("umkm.a@jemari.com", "ALL", "UNKNOWN", null, "updated_desc"));
        assertEquals(HttpStatus.BAD_REQUEST, badStatus.getStatus());

        AppException badSort = assertThrows(AppException.class,
                () -> monitoringService.getMonitoringItems("umkm.a@jemari.com", "ALL", "ALL", null, "random_sort"));
        assertEquals(HttpStatus.BAD_REQUEST, badSort.getStatus());
    }

    private ServiceRequest createRequest(Long id, String title, String category, RequestStatus status,
                                         LocalDate deadline, boolean active, LocalDateTime updatedAt) {
        ServiceRequest req = new ServiceRequest(
                umkmA, title, category, "Deskripsi", new BigDecimal("200000"), deadline);
        req.setId(id);
        req.setStatus(status);
        req.setActive(active);
        setField(req, "createdAt", updatedAt.minusDays(1));
        setField(req, "updatedAt", updatedAt);
        return req;
    }

    private Project createProject(Long id, ServicePackage pkg, ProjectStatus status, LocalDateTime updatedAt) {
        Project project = new Project(umkmA, pkg, new BigDecimal("400000"), "Catatan");
        setField(project, "id", id);
        project.setStatus(status);
        setField(project, "createdAt", updatedAt.minusDays(1));
        setField(project, "updatedAt", updatedAt);
        return project;
    }

    private MonitoringItemResponse findItem(MonitoringListResponse list, MonitoringItemType type, Long id) {
        return list.getItems().stream()
                .filter(i -> i.getItemType() == type && i.getId().equals(id))
                .findFirst()
                .orElseThrow();
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
