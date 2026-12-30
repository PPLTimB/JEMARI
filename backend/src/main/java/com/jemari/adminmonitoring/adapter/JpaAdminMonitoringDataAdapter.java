package com.jemari.adminmonitoring.adapter;

import com.jemari.adminmonitoring.dto.AdminMonitoringItemResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringPageResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringSummaryResponse;
import com.jemari.adminmonitoring.port.AdminMonitoringDataPort;
import com.jemari.common.exception.AppException;
import com.jemari.escrow.EscrowRepository;
import com.jemari.escrow.EscrowTransaction;
import com.jemari.project.Project;
import com.jemari.project.ProjectRepository;
import com.jemari.request.RequestRepository;
import com.jemari.request.ServiceRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Component
@Transactional(readOnly = true)
public class JpaAdminMonitoringDataAdapter implements AdminMonitoringDataPort {

    private final RequestRepository requestRepository;
    private final ProjectRepository projectRepository;
    private final EscrowRepository escrowRepository;

    public JpaAdminMonitoringDataAdapter(
            RequestRepository requestRepository,
            ProjectRepository projectRepository,
            EscrowRepository escrowRepository) {
        this.requestRepository = requestRepository;
        this.projectRepository = projectRepository;
        this.escrowRepository = escrowRepository;
    }

    @Override
    public AdminMonitoringSummaryResponse getSummary() {
        List<ServiceRequest> requests = requestRepository.findAll();
        List<Project> projects = projectRepository.findAll();
        List<EscrowTransaction> escrows = escrowRepository.findAll();

        long openRequests = requests.stream()
                .filter(r -> r.getStatus() != null && r.getStatus().name().equalsIgnoreCase("TERBUKA"))
                .count();
        long activeProjects = projects.stream()
                .filter(p -> p.getStatus() != null && p.getStatus().name().equalsIgnoreCase("BERJALAN"))
                .count();
        long heldEscrows = escrows.stream()
                .filter(e -> e.getStatus() != null && e.getStatus().name().equalsIgnoreCase("DITAHAN"))
                .count();
        long releasedEscrows = escrows.stream()
                .filter(e -> e.getStatus() != null && e.getStatus().name().equalsIgnoreCase("DILEPASKAN"))
                .count();

        return new AdminMonitoringSummaryResponse(
                requests.size(),
                projects.size(),
                escrows.size(),
                openRequests,
                activeProjects,
                heldEscrows,
                releasedEscrows
        );
    }

    @Override
    public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getRequests(
            String status, String keyword, int page, int size) {
        String statusFilter = normalize(status);
        String kw = normalize(keyword);

        List<AdminMonitoringItemResponse> filtered = requestRepository.findAll().stream()
                .filter(r -> statusFilter == null || (r.getStatus() != null && r.getStatus().name().equalsIgnoreCase(statusFilter)))
                .filter(r -> kw == null || (r.getTitle() != null && r.getTitle().toLowerCase(Locale.ROOT).contains(kw.toLowerCase(Locale.ROOT))))
                .sorted(Comparator.comparing(ServiceRequest::getId).reversed())
                .map(this::toRequestItem)
                .toList();

        return paginate(filtered, page, size);
    }

    @Override
    public AdminMonitoringItemResponse getRequestById(Long id) {
        ServiceRequest request = requestRepository.findById(id)
                .orElseThrow(() -> new AppException("Request tidak ditemukan", HttpStatus.NOT_FOUND));
        return toRequestItem(request);
    }

    @Override
    public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getProjects(
            String status, String keyword, int page, int size) {
        String statusFilter = normalize(status);
        String kw = normalize(keyword);

        List<AdminMonitoringItemResponse> filtered = projectRepository.findAll().stream()
                .filter(p -> statusFilter == null || (p.getStatus() != null && p.getStatus().name().equalsIgnoreCase(statusFilter)))
                .filter(p -> kw == null || resolveProjectTitle(p).toLowerCase(Locale.ROOT).contains(kw.toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing(Project::getId).reversed())
                .map(this::toProjectItem)
                .toList();

        return paginate(filtered, page, size);
    }

    @Override
    public AdminMonitoringItemResponse getProjectById(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new AppException("Project tidak ditemukan", HttpStatus.NOT_FOUND));
        return toProjectItem(project);
    }

    @Override
    public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getEscrows(
            String status, int page, int size) {
        String statusFilter = normalize(status);

        List<AdminMonitoringItemResponse> filtered = escrowRepository.findAll().stream()
                .filter(e -> statusFilter == null || (e.getStatus() != null && e.getStatus().name().equalsIgnoreCase(statusFilter)))
                .sorted(Comparator.comparing(EscrowTransaction::getId).reversed())
                .map(this::toEscrowItem)
                .toList();

        return paginate(filtered, page, size);
    }

    @Override
    public AdminMonitoringItemResponse getEscrowById(Long id) {
        EscrowTransaction escrow = escrowRepository.findById(id)
                .orElseThrow(() -> new AppException("Transaksi escrow tidak ditemukan", HttpStatus.NOT_FOUND));
        return toEscrowItem(escrow);
    }

    private String resolveProjectTitle(Project p) {
        if (p.getServicePackage() != null && p.getServicePackage().getTitle() != null) {
            return p.getServicePackage().getTitle();
        }
        return "Project #" + p.getId();
    }

    private AdminMonitoringItemResponse toRequestItem(ServiceRequest r) {
        String owner = (r.getUmkmProfile() != null && r.getUmkmProfile().getBusinessName() != null)
                ? r.getUmkmProfile().getBusinessName()
                : "-";
        String amount = r.getBudget() != null ? r.getBudget().toPlainString() : null;
        String createdAt = r.getCreatedAt() != null ? r.getCreatedAt().toString() : null;
        return new AdminMonitoringItemResponse(
                r.getId(),
                "REQUEST",
                r.getTitle(),
                r.getStatus() != null ? r.getStatus().name() : null,
                owner,
                amount,
                createdAt
        );
    }

    private AdminMonitoringItemResponse toProjectItem(Project p) {
        String owner = (p.getUmkmProfile() != null && p.getUmkmProfile().getBusinessName() != null)
                ? p.getUmkmProfile().getBusinessName()
                : "-";
        String amount = p.getPrice() != null ? p.getPrice().toPlainString() : null;
        String createdAt = p.getCreatedAt() != null ? p.getCreatedAt().toString() : null;
        return new AdminMonitoringItemResponse(
                p.getId(),
                "PROJECT",
                resolveProjectTitle(p),
                p.getStatus() != null ? p.getStatus().name() : null,
                owner,
                amount,
                createdAt
        );
    }

    private AdminMonitoringItemResponse toEscrowItem(EscrowTransaction e) {
        String title = "Escrow #" + e.getId();
        String owner = (e.getProject() != null && e.getProject().getUmkmProfile() != null
                && e.getProject().getUmkmProfile().getBusinessName() != null)
                ? e.getProject().getUmkmProfile().getBusinessName()
                : "-";
        String amount = e.getTotalAmount() != null ? e.getTotalAmount().toPlainString() : null;
        String createdAt = e.getCreatedAt() != null ? e.getCreatedAt().toString() : null;
        return new AdminMonitoringItemResponse(
                e.getId(),
                "ESCROW",
                title,
                e.getStatus() != null ? e.getStatus().name() : null,
                owner,
                amount,
                createdAt
        );
    }

    private AdminMonitoringPageResponse<AdminMonitoringItemResponse> paginate(
            List<AdminMonitoringItemResponse> all, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? 10 : size;
        long totalElements = all.size();
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / safeSize);

        int fromIndex = safePage * safeSize;
        if (fromIndex >= all.size()) {
            return new AdminMonitoringPageResponse<>(List.of(), safePage, safeSize, totalElements, totalPages);
        }
        int toIndex = Math.min(fromIndex + safeSize, all.size());
        return new AdminMonitoringPageResponse<>(
                all.subList(fromIndex, toIndex), safePage, safeSize, totalElements, totalPages);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}