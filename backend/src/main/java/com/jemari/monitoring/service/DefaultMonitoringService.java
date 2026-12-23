package com.jemari.monitoring.service;

import com.jemari.application.ApplicationRepository;
import com.jemari.application.ApplicationStatus;
import com.jemari.common.dto.ErrorDetail;
import com.jemari.common.exception.AppException;
import com.jemari.monitoring.dto.MonitoringItemResponse;
import com.jemari.monitoring.dto.MonitoringItemType;
import com.jemari.monitoring.dto.MonitoringListResponse;
import com.jemari.monitoring.dto.MonitoringStatus;
import com.jemari.monitoring.dto.MonitoringSummaryResponse;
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
import com.jemari.workapproval.entity.WorkApproval;
import com.jemari.workapproval.repository.WorkApprovalRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DefaultMonitoringService implements MonitoringService {

    private static final Set<String> VALID_TYPES = Set.of("ALL", "REQUEST", "PROJECT");
    private static final Set<String> VALID_SORTS = Set.of(
            "updated_desc", "updated_asc", "created_desc", "deadline_asc", "applicants_desc"
    );

    private final UmkmProfileRepository umkmProfileRepository;
    private final RequestRepository requestRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final WorkApprovalRepository workApprovalRepository;
    private final RevisionRequestRepository revisionRequestRepository;
    private final ProjectReviewRepository projectReviewRepository;

    public DefaultMonitoringService(UmkmProfileRepository umkmProfileRepository,
                                    RequestRepository requestRepository,
                                    ApplicationRepository applicationRepository,
                                    ProjectRepository projectRepository,
                                    WorkApprovalRepository workApprovalRepository,
                                    RevisionRequestRepository revisionRequestRepository,
                                    ProjectReviewRepository projectReviewRepository) {
        this.umkmProfileRepository = umkmProfileRepository;
        this.requestRepository = requestRepository;
        this.applicationRepository = applicationRepository;
        this.projectRepository = projectRepository;
        this.workApprovalRepository = workApprovalRepository;
        this.revisionRequestRepository = revisionRequestRepository;
        this.projectReviewRepository = projectReviewRepository;
    }

    @Override
    public MonitoringSummaryResponse getSummary(String userEmail) {
        UmkmProfile umkmProfile = getUmkmProfile(userEmail);
        Long umkmProfileId = umkmProfile.getId();

        List<ServiceRequest> requests = requestRepository.findByUmkmProfileIdOrderByUpdatedAtDesc(umkmProfileId);
        List<Project> projects = projectRepository.findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(umkmProfileId);

        Map<Long, ApplicantCounts> applicantCountsByRequestId = fetchApplicantCounts(requests);
        Set<Long> approvedProjectIds = fetchWorkApprovals(projects).keySet();

        MonitoringSummaryResponse summary = new MonitoringSummaryResponse();

        long openRequests = 0;
        long inProgressRequests = 0;
        long completedRequests = 0;
        long closedRequests = 0;
        long inactiveRequests = 0;

        long pendingApplicants = 0;
        long acceptedApplicants = 0;
        long rejectedApplicants = 0;
        long withdrawnApplicants = 0;

        for (ServiceRequest req : requests) {
            if (!req.isActive()) {
                inactiveRequests++;
            }
            switch (req.getStatus()) {
                case OPEN -> openRequests++;
                case IN_PROGRESS -> inProgressRequests++;
                case COMPLETED -> completedRequests++;
                case CLOSED -> closedRequests++;
            }
            ApplicantCounts counts = applicantCountsByRequestId.get(req.getId());
            if (counts != null) {
                pendingApplicants += counts.pending;
                acceptedApplicants += counts.accepted;
                rejectedApplicants += counts.rejected;
                withdrawnApplicants += counts.withdrawn;
            }
        }

        long awaitingPaymentProjects = 0;
        long runningProjects = 0;
        long completedProjects = 0;
        long cancelledProjects = 0;
        long approvedWorkProjects = 0;

        for (Project project : projects) {
            switch (project.getStatus()) {
                case MENUNGGU_PEMBAYARAN -> awaitingPaymentProjects++;
                case BERJALAN -> runningProjects++;
                case SELESAI -> completedProjects++;
                case DIBATALKAN -> cancelledProjects++;
            }
            if (approvedProjectIds.contains(project.getId())) {
                approvedWorkProjects++;
            }
        }

        long totalRequests = requests.size();
        long totalProjects = projects.size();
        long totalActiveApplicants = pendingApplicants + acceptedApplicants + rejectedApplicants;
        long totalAllApplicants = totalActiveApplicants + withdrawnApplicants;

        summary.setTotalItems(totalRequests + totalProjects);
        summary.setDibukaCount(openRequests);
        summary.setDiprosesCount(inProgressRequests + runningProjects);
        summary.setSelesaiCount(completedRequests + completedProjects);
        summary.setMenungguPembayaranCount(awaitingPaymentProjects);
        summary.setDitutupCount(closedRequests);
        summary.setDibatalkanCount(cancelledProjects);

        summary.setTotalRequests(totalRequests);
        summary.setOpenRequests(openRequests);
        summary.setInProgressRequests(inProgressRequests);
        summary.setCompletedRequests(completedRequests);
        summary.setClosedRequests(closedRequests);
        summary.setInactiveRequests(inactiveRequests);

        summary.setTotalApplicants(totalActiveApplicants);
        summary.setTotalAllApplicants(totalAllApplicants);
        summary.setPendingApplicants(pendingApplicants);
        summary.setAcceptedApplicants(acceptedApplicants);
        summary.setRejectedApplicants(rejectedApplicants);
        summary.setWithdrawnApplicants(withdrawnApplicants);

        summary.setTotalProjects(totalProjects);
        summary.setAwaitingPaymentProjects(awaitingPaymentProjects);
        summary.setRunningProjects(runningProjects);
        summary.setCompletedProjects(completedProjects);
        summary.setCancelledProjects(cancelledProjects);
        summary.setApprovedWorkProjects(approvedWorkProjects);

        return summary;
    }

    @Override
    public MonitoringListResponse getMonitoringItems(String userEmail,
                                                     String type,
                                                     String status,
                                                     String search,
                                                     String sort) {
        String normalizedType = normalizeType(type);
        MonitoringStatus filterStatus = parseStatusFilter(status);
        String normalizedSort = normalizeSort(sort);
        String trimmedSearch = search == null ? "" : search.trim();
        String lowerSearch = trimmedSearch.toLowerCase(Locale.ROOT);

        UmkmProfile umkmProfile = getUmkmProfile(userEmail);
        Long umkmProfileId = umkmProfile.getId();

        List<ServiceRequest> requests = requestRepository.findByUmkmProfileIdOrderByUpdatedAtDesc(umkmProfileId);
        List<Project> projects = projectRepository.findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(umkmProfileId);

        Map<Long, ApplicantCounts> applicantCountsByRequestId = fetchApplicantCounts(requests);
        Map<Long, Project> linkedProjectByRequestId = buildLinkedProjectByRequestId(projects);
        Map<Long, WorkApproval> workApprovalsByProjectId = fetchWorkApprovals(projects);
        Map<Long, Integer> activeRevisionsByProjectId = fetchActiveRevisionsCount(projects);
        Set<Long> reviewedProjectIds = fetchReviewedProjectIds(projects);

        LocalDate today = LocalDate.now();
        List<MonitoringItemResponse> allItems = new ArrayList<>(requests.size() + projects.size());

        for (ServiceRequest req : requests) {
            allItems.add(mapRequestItem(
                    req,
                    applicantCountsByRequestId.getOrDefault(req.getId(), ApplicantCounts.EMPTY),
                    linkedProjectByRequestId.get(req.getId()),
                    today
            ));
        }

        for (Project project : projects) {
            allItems.add(mapProjectItem(
                    project,
                    workApprovalsByProjectId.get(project.getId()),
                    activeRevisionsByProjectId.getOrDefault(project.getId(), 0),
                    reviewedProjectIds.contains(project.getId())
            ));
        }

        int totalUnfiltered = allItems.size();

        List<MonitoringItemResponse> filtered = allItems.stream()
                .filter(item -> matchesType(item, normalizedType))
                .filter(item -> matchesStatus(item, filterStatus))
                .filter(item -> matchesSearch(item, lowerSearch))
                .sorted(buildComparator(normalizedSort))
                .toList();

        Map<String, String> appliedFilters = new LinkedHashMap<>();
        appliedFilters.put("type", normalizedType);
        appliedFilters.put("status", filterStatus == null ? "ALL" : filterStatus.name());
        appliedFilters.put("search", trimmedSearch);
        appliedFilters.put("sort", normalizedSort);

        return new MonitoringListResponse(filtered, filtered.size(), totalUnfiltered, appliedFilters);
    }

    private UmkmProfile getUmkmProfile(String userEmail) {
        return umkmProfileRepository.findByUserEmail(userEmail)
                .orElseThrow(() -> new AppException("Profil UMKM tidak ditemukan", HttpStatus.NOT_FOUND));
    }

    private Map<Long, ApplicantCounts> fetchApplicantCounts(List<ServiceRequest> requests) {
        if (requests.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> requestIds = requests.stream().map(ServiceRequest::getId).toList();
        List<Object[]> rows = applicationRepository.countByRequestIdsGroupByStatus(requestIds);
        Map<Long, ApplicantCounts> result = new HashMap<>();
        for (Object[] row : rows) {
            Long requestId = (Long) row[0];
            ApplicationStatus appStatus = (ApplicationStatus) row[1];
            long count = ((Number) row[2]).longValue();
            ApplicantCounts counts = result.computeIfAbsent(requestId, id -> new ApplicantCounts());
            switch (appStatus) {
                case PENDING -> counts.pending += count;
                case ACCEPTED -> counts.accepted += count;
                case REJECTED -> counts.rejected += count;
                case WITHDRAWN -> counts.withdrawn += count;
            }
        }
        return result;
    }

    private Map<Long, Project> buildLinkedProjectByRequestId(List<Project> projects) {
        Map<Long, Project> map = new HashMap<>();
        for (Project project : projects) {
            if (project.getApplication() != null && project.getApplication().getServiceRequest() != null) {
                Long requestId = project.getApplication().getServiceRequest().getId();
                map.merge(requestId, project, (existing, candidate) -> {
                    if (existing.getStatus() == ProjectStatus.DIBATALKAN
                            && candidate.getStatus() != ProjectStatus.DIBATALKAN) {
                        return candidate;
                    }
                    return existing;
                });
            }
        }
        return map;
    }

    private Map<Long, WorkApproval> fetchWorkApprovals(List<Project> projects) {
        if (projects.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> projectIds = projects.stream().map(Project::getId).toList();
        return workApprovalRepository.findByProjectIdIn(projectIds).stream()
                .collect(Collectors.toMap(
                        WorkApproval::getProjectId,
                        Function.identity(),
                        (first, second) -> first
                ));
    }

    private Map<Long, Integer> fetchActiveRevisionsCount(List<Project> projects) {
        if (projects.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> projectIds = projects.stream().map(Project::getId).toList();
        List<Object[]> rows = revisionRequestRepository.countActiveByOrderIds(projectIds);
        Map<Long, Integer> result = new HashMap<>();
        for (Object[] row : rows) {
            Long orderId = (Long) row[0];
            int count = ((Number) row[1]).intValue();
            result.put(orderId, count);
        }
        return result;
    }

    private Set<Long> fetchReviewedProjectIds(List<Project> projects) {
        if (projects.isEmpty()) {
            return Collections.emptySet();
        }
        List<Long> projectIds = projects.stream().map(Project::getId).toList();
        return new HashSet<>(projectReviewRepository.findReviewedProjectIds(projectIds));
    }

    private MonitoringItemResponse mapRequestItem(ServiceRequest req,
                                                  ApplicantCounts counts,
                                                  Project linkedProject,
                                                  LocalDate today) {
        MonitoringStatus monitoringStatus = MonitoringStatus.fromRequestStatus(req.getStatus());

        MonitoringItemResponse item = new MonitoringItemResponse();
        item.setItemType(MonitoringItemType.REQUEST);
        item.setId(req.getId());
        item.setTitle(req.getTitle());
        item.setCategory(req.getCategory());
        item.setRawStatus(req.getStatus().name());
        item.setMonitoringStatus(monitoringStatus);
        item.setMonitoringLabel(monitoringStatus.getLabel());
        item.setProgressStep(monitoringStatus.getProgressStep());
        item.setAmount(req.getBudget());
        item.setCreatedAt(req.getCreatedAt());
        item.setUpdatedAt(req.getUpdatedAt());

        item.setDeadline(req.getDeadline());
        item.setIsActive(req.isActive());
        boolean isOpenOrRunning = req.getStatus() == RequestStatus.OPEN
                || req.getStatus() == RequestStatus.IN_PROGRESS;
        boolean overdue = req.getDeadline() != null && req.getDeadline().isBefore(today) && isOpenOrRunning;
        item.setIsOverdue(overdue);

        long activeApplicants = counts.pending + counts.accepted + counts.rejected;
        long allApplicants = activeApplicants + counts.withdrawn;
        item.setTotalApplicants(activeApplicants);
        item.setTotalAllApplicants(allApplicants);
        item.setPendingApplicants(counts.pending);
        item.setAcceptedApplicants(counts.accepted);
        item.setRejectedApplicants(counts.rejected);
        item.setWithdrawnApplicants(counts.withdrawn);

        if (linkedProject != null) {
            MonitoringStatus linkedStatus = MonitoringStatus.fromProjectStatus(linkedProject.getStatus());
            item.setLinkedProjectId(linkedProject.getId());
            item.setLinkedProjectStatus(linkedProject.getStatus().name());
            item.setLinkedProjectLabel(linkedStatus.getLabel());
        }

        return item;
    }

    private MonitoringItemResponse mapProjectItem(Project project,
                                                  WorkApproval approval,
                                                  int activeRevisionsCount,
                                                  boolean hasReview) {
        MonitoringStatus monitoringStatus = MonitoringStatus.fromProjectStatus(project.getStatus());
        ServicePackage pkg = project.getServicePackage();
        String packageName = pkg != null ? pkg.getTitle() : null;
        String title = (packageName != null && !packageName.isBlank())
                ? packageName
                : "Proyek #" + project.getId();

        MonitoringItemResponse item = new MonitoringItemResponse();
        item.setItemType(MonitoringItemType.PROJECT);
        item.setId(project.getId());
        item.setTitle(title);
        item.setCategory(pkg != null ? pkg.getCategory() : null);
        item.setRawStatus(project.getStatus().name());
        item.setMonitoringStatus(monitoringStatus);
        item.setMonitoringLabel(monitoringStatus.getLabel());
        item.setProgressStep(monitoringStatus.getProgressStep());
        item.setAmount(project.getPrice());
        item.setCreatedAt(project.getCreatedAt());
        item.setUpdatedAt(project.getUpdatedAt());

        item.setServicePackageId(pkg != null ? pkg.getId() : null);
        item.setServicePackageName(packageName);
        if (project.getApplication() != null) {
            item.setApplicationId(project.getApplication().getId());
            if (project.getApplication().getServiceRequest() != null) {
                item.setLinkedRequestId(project.getApplication().getServiceRequest().getId());
                item.setLinkedRequestTitle(project.getApplication().getServiceRequest().getTitle());
            }
        }
        item.setNotes(project.getNotes());
        item.setHasWorkApproval(approval != null);
        if (approval != null) {
            item.setWorkApprovedAt(approval.getApprovedAt());
            item.setWorkApprovalAmountReleased(approval.getAmountReleased());
        }
        item.setActiveRevisionsCount(activeRevisionsCount);
        item.setHasReview(hasReview);

        return item;
    }

    private String normalizeType(String type) {
        if (type == null || type.isBlank()) {
            return "ALL";
        }
        String normalized = type.trim().toUpperCase(Locale.ROOT);
        if (!VALID_TYPES.contains(normalized)) {
            throw new AppException(
                    "Parameter type tidak valid. Nilai yang didukung: ALL, REQUEST, PROJECT",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("type", "Nilai type tidak dikenali: " + type))
            );
        }
        return normalized;
    }

    private MonitoringStatus parseStatusFilter(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if ("ALL".equals(normalized)) {
            return null;
        }
        try {
            return MonitoringStatus.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new AppException(
                    "Parameter status tidak valid. Nilai yang didukung: ALL, DIBUKA, DIPROSES, SELESAI, MENUNGGU_PEMBAYARAN, DITUTUP, DIBATALKAN",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("status", "Nilai status tidak dikenali: " + status))
            );
        }
    }

    private String normalizeSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return "updated_desc";
        }
        String normalized = sort.trim().toLowerCase(Locale.ROOT);
        if (!VALID_SORTS.contains(normalized)) {
            throw new AppException(
                    "Parameter sort tidak valid. Nilai yang didukung: updated_desc, updated_asc, created_desc, deadline_asc, applicants_desc",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("sort", "Nilai sort tidak dikenali: " + sort))
            );
        }
        return normalized;
    }

    private boolean matchesType(MonitoringItemResponse item, String normalizedType) {
        if ("ALL".equals(normalizedType)) {
            return true;
        }
        return item.getItemType().name().equals(normalizedType);
    }

    private boolean matchesStatus(MonitoringItemResponse item, MonitoringStatus filterStatus) {
        if (filterStatus == null) {
            return true;
        }
        return item.getMonitoringStatus() == filterStatus;
    }

    private boolean matchesSearch(MonitoringItemResponse item, String lowerSearch) {
        if (lowerSearch.isEmpty()) {
            return true;
        }
        if (item.getItemType() == MonitoringItemType.REQUEST) {
            return containsIgnoreCase(item.getTitle(), lowerSearch)
                    || containsIgnoreCase(item.getCategory(), lowerSearch);
        }
        return containsIgnoreCase(item.getServicePackageName(), lowerSearch)
                || containsIgnoreCase(item.getTitle(), lowerSearch)
                || containsIgnoreCase(item.getNotes(), lowerSearch)
                || containsIgnoreCase(item.getLinkedRequestTitle(), lowerSearch);
    }

    private boolean containsIgnoreCase(String value, String lowerNeedle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }

    private Comparator<MonitoringItemResponse> buildComparator(String sort) {
        Comparator<LocalDateTime> dateDesc = Comparator.nullsLast(Comparator.reverseOrder());
        Comparator<LocalDateTime> dateAsc = Comparator.nullsLast(Comparator.naturalOrder());

        Comparator<MonitoringItemResponse> byUpdatedDesc = Comparator
                .comparing(this::effectiveUpdatedAt, dateDesc)
                .thenComparing(MonitoringItemResponse::getId, Comparator.nullsLast(Comparator.reverseOrder()));

        return switch (sort) {
            case "updated_asc" -> Comparator
                    .comparing(this::effectiveUpdatedAt, dateAsc)
                    .thenComparing(MonitoringItemResponse::getId, Comparator.nullsLast(Comparator.naturalOrder()));
            case "created_desc" -> Comparator
                    .comparing(MonitoringItemResponse::getCreatedAt, dateDesc)
                    .thenComparing(MonitoringItemResponse::getId, Comparator.nullsLast(Comparator.reverseOrder()));
            case "deadline_asc" -> Comparator
                    .comparing(MonitoringItemResponse::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(byUpdatedDesc);
            case "applicants_desc" -> Comparator
                    .comparing(MonitoringItemResponse::getTotalApplicants, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(byUpdatedDesc);
            default -> byUpdatedDesc;
        };
    }

    private LocalDateTime effectiveUpdatedAt(MonitoringItemResponse item) {
        return item.getUpdatedAt() != null ? item.getUpdatedAt() : item.getCreatedAt();
    }

    private static class ApplicantCounts {
        private static final ApplicantCounts EMPTY = new ApplicantCounts();
        private long pending;
        private long accepted;
        private long rejected;
        private long withdrawn;
    }
}
