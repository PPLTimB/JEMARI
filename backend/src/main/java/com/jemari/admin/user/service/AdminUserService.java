package com.jemari.admin.user.service;

import com.jemari.admin.user.dto.AdminUserDetailResponse;
import com.jemari.admin.user.dto.AdminUserPageResponse;
import com.jemari.admin.user.dto.AdminUserSummaryResponse;
import com.jemari.admin.user.dto.CreateAdminUserRequest;
import com.jemari.admin.user.dto.UpdateUserStatusRequest;
import com.jemari.admin.user.dto.UserStatusLogResponse;
import com.jemari.admin.user.entity.AccountStatus;
import com.jemari.admin.user.entity.UserStatusAction;
import com.jemari.admin.user.entity.UserStatusLog;
import com.jemari.admin.user.gateway.AdminUserAccountGateway;
import com.jemari.admin.user.gateway.AdminUserRelationGateway;
import com.jemari.admin.user.gateway.AdminUserRelationGateway.ProjectCounts;
import com.jemari.admin.user.repository.UserStatusLogRepository;
import com.jemari.auth.dto.RegisterRequest;
import com.jemari.common.dto.ErrorDetail;
import com.jemari.common.exception.AppException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.dto.FreelancerProfileRequest;
import com.jemari.umkm.UmkmProfile;
import com.jemari.user.Role;
import com.jemari.user.User;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Service pengelolaan akun pengguna (UMKM dan FREELANCER) oleh Admin (PBI-28, JRI-41, UC-25, FR-15).
 *
 * <p>Asumsi sementara (untuk konfirmasi PM):
 * <ul>
 *     <li>Proyek yang sedang berjalan = proyek berstatus selain {@code SELESAI} dan {@code DIBATALKAN}.</li>
 *     <li>Admin hanya mengelola akun {@code UMKM} dan {@code FREELANCER}; akun {@code ADMIN} tidak ditampilkan
 *         di daftar dan tidak dapat diubah status maupun dihapus lewat API ini.</li>
 *     <li>Penghapusan akun hanya diizinkan jika tidak memiliki data proyek (status apa pun) maupun
 *         {@code revision_requests}. Data profil, keahlian, pengalaman, portofolio, request, lamaran,
 *         dan shortlist dapat ikut terhapus lewat FK {@code ON DELETE CASCADE} di skema yang ada.</li>
 *     <li>Penambahan akun oleh admin mengikuti validasi {@code RegisterRequest} (UMKM) dan
 *         {@code FreelancerProfileRequest} (FREELANCER) tanpa nilai default karangan.</li>
 *     <li>Penonaktifan bersifat dapat dibalik (aktifkan kembali) dan tidak menghapus data.</li>
 * </ul>
 */
@Service
public class AdminUserService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    static final String MSG_SELF_DEACTIVATE = "Akun admin tidak dapat dinonaktifkan secara mandiri";
    static final String MSG_ADMIN_NOT_MANAGEABLE = "Akun admin tidak dapat dikelola melalui menu ini";
    static final String MSG_ACTIVE_PROJECT_EXISTS = "Akun masih terikat dengan proyek aktif";
    static final String MSG_DELETE_HAS_PROJECTS =
            "Akun tidak dapat dihapus karena masih memiliki data proyek terkait. Silakan nonaktifkan akun sebagai gantinya.";
    static final String MSG_DELETE_HAS_REVISIONS =
            "Akun tidak dapat dihapus karena masih memiliki data permintaan revisi terkait. Silakan nonaktifkan akun sebagai gantinya.";
    static final String MSG_DELETE_HAS_RELATIONS =
            "Akun tidak dapat dihapus karena masih memiliki data terkait. Silakan nonaktifkan akun sebagai gantinya.";

    private final AdminUserAccountGateway accountGateway;
    private final AdminUserRelationGateway relationGateway;
    private final UserStatusLogRepository statusLogRepository;

    public AdminUserService(
            AdminUserAccountGateway accountGateway,
            AdminUserRelationGateway relationGateway,
            UserStatusLogRepository statusLogRepository
    ) {
        this.accountGateway = accountGateway;
        this.relationGateway = relationGateway;
        this.statusLogRepository = statusLogRepository;
    }

    @Transactional(readOnly = true)
    public AdminUserPageResponse listUsers(String roleParam, String statusParam, String q, Integer pageParam, Integer sizeParam) {
        int page = pageParam == null ? DEFAULT_PAGE : pageParam;
        int size = sizeParam == null ? DEFAULT_SIZE : sizeParam;
        validatePagination(page, size);

        Role roleFilter = parseOptionalRoleFilter(roleParam);
        AccountStatus statusFilter = parseOptionalStatusFilter(statusParam);
        String keyword = StringUtils.hasText(q) ? q.trim().toLowerCase(Locale.ROOT) : null;

        // Keterbatasan Opsi A: pemuatan daftar user dan nama profil dilakukan sekali (menghindari N+1),
        // lalu filter dan paginasi dilakukan di memori karena UserRepository belum memiliki query filter.
        List<User> allUsers = accountGateway.findAllUsers();
        Map<Long, String> umkmNames = accountGateway.findAllUmkmNamesByUserId();
        Map<Long, String> freelancerNames = accountGateway.findAllFreelancerNamesByUserId();

        List<AdminUserSummaryResponse> filtered = allUsers.stream()
                .filter(user -> user.getRole() == Role.UMKM || user.getRole() == Role.FREELANCER)
                .filter(user -> roleFilter == null || user.getRole() == roleFilter)
                .filter(user -> statusFilter == null || AccountStatus.fromActiveFlag(user.isActive()) == statusFilter)
                .map(user -> toSummary(user, resolveName(user, umkmNames, freelancerNames)))
                .filter(summary -> matchesKeyword(summary, keyword))
                .sorted(Comparator
                        .comparing(AdminUserSummaryResponse::createdAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(AdminUserSummaryResponse::id, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        long totalElements = filtered.size();
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);

        int fromIndex = page * size;
        List<AdminUserSummaryResponse> content;
        if (fromIndex >= filtered.size()) {
            content = List.of();
        } else {
            int toIndex = Math.min(fromIndex + size, filtered.size());
            content = filtered.subList(fromIndex, toIndex);
        }

        return new AdminUserPageResponse(content, page, size, totalElements, totalPages);
    }

    @Transactional(readOnly = true)
    public AdminUserDetailResponse getUserDetail(Long targetUserId) {
        User target = accountGateway.getUserById(targetUserId);
        rejectIfAdminTarget(target);
        return buildDetailResponse(target);
    }

    @Transactional
    public AdminUserDetailResponse createUser(Long adminUserId, CreateAdminUserRequest request) {
        if (request.role() != Role.UMKM && request.role() != Role.FREELANCER) {
            throw new AppException(
                    "Peran yang diperbolehkan hanya UMKM atau FREELANCER",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("role", "Peran yang diperbolehkan hanya UMKM atau FREELANCER"))
            );
        }

        String trimmedEmail = request.email().trim();
        User createdUser;
        if (request.role() == Role.UMKM) {
            validateUmkmCreationFields(request);
            RegisterRequest registerRequest = new RegisterRequest();
            registerRequest.setEmail(trimmedEmail);
            registerRequest.setPassword(request.password());
            registerRequest.setBusinessName(request.businessName().trim());
            registerRequest.setCategory(request.category().trim());
            registerRequest.setBusinessScale(request.businessScale());
            registerRequest.setDescription(trimToNull(request.description()));
            registerRequest.setPhoneNumber(trimToNull(request.phoneNumber()));
            registerRequest.setContactEmail(trimToNull(request.contactEmail()));
            createdUser = accountGateway.registerUmkm(registerRequest);
        } else {
            validateFreelancerCreationFields(request);
            if (accountGateway.existsByEmail(trimmedEmail)) {
                throw new AppException("Email sudah terdaftar", HttpStatus.CONFLICT);
            }
            FreelancerProfileRequest profileRequest = new FreelancerProfileRequest();
            profileRequest.setFullName(request.fullName().trim());
            profileRequest.setPhoneNumber(request.phoneNumber().trim());
            profileRequest.setBio(trimToNull(request.bio()));
            profileRequest.setHeadline(trimToNull(request.headline()));
            profileRequest.setCity(trimToNull(request.city()));
            profileRequest.setProvince(trimToNull(request.province()));
            profileRequest.setAvatarUrl(trimToNull(request.avatarUrl()));
            createdUser = accountGateway.createFreelancer(trimmedEmail, request.password(), profileRequest);
        }

        saveLog(
                adminUserId,
                createdUser,
                UserStatusAction.CREATE,
                null,
                AccountStatus.fromActiveFlag(createdUser.isActive()).name(),
                trimToNull(request.reason())
        );

        return buildDetailResponse(createdUser);
    }

    @Transactional
    public AdminUserDetailResponse updateUserStatus(Long adminUserId, Long targetUserId, UpdateUserStatusRequest request) {
        AccountStatus targetStatus = parseRequiredStatus(request.status());

        // Urutan pengecekan wajib: 1) diri sendiri, 2) keberadaan user, 3) target ADMIN, 4) proyek berjalan.
        if (adminUserId.equals(targetUserId)) {
            String message = targetStatus == AccountStatus.INACTIVE ? MSG_SELF_DEACTIVATE : MSG_ADMIN_NOT_MANAGEABLE;
            throw new AppException(message, HttpStatus.FORBIDDEN);
        }

        User target = accountGateway.getUserById(targetUserId);
        rejectIfAdminTarget(target);

        AccountStatus currentStatus = AccountStatus.fromActiveFlag(target.isActive());
        if (currentStatus == targetStatus) {
            String message = targetStatus == AccountStatus.ACTIVE
                    ? "Akun sudah berstatus aktif"
                    : "Akun sudah berstatus nonaktif";
            throw new AppException(message, HttpStatus.CONFLICT);
        }

        if (targetStatus == AccountStatus.INACTIVE) {
            ProjectCounts counts = relationGateway.countProjects(target);
            if (counts.activeProjects() > 0) {
                throw new AppException(MSG_ACTIVE_PROJECT_EXISTS, HttpStatus.CONFLICT);
            }
            accountGateway.deactivate(targetUserId);
            target.setActive(false);
        } else {
            accountGateway.activate(targetUserId);
            target.setActive(true);
        }

        UserStatusAction action = targetStatus == AccountStatus.ACTIVE
                ? UserStatusAction.ACTIVATE
                : UserStatusAction.DEACTIVATE;
        saveLog(
                adminUserId,
                target,
                action,
                currentStatus.name(),
                targetStatus.name(),
                trimToNull(request.reason())
        );

        // TODO: Kirim notifikasi perubahan status akun ke pengguna melalui NotificationService milik Clavin setelah tersedia di develop.

        return buildDetailResponse(target);
    }

    @Transactional
    public void deleteUser(Long adminUserId, Long targetUserId) {
        // Urutan pengecekan wajib: 1) diri sendiri, 2) keberadaan user, 3) target ADMIN, 4) data terkait.
        if (adminUserId.equals(targetUserId)) {
            throw new AppException(MSG_ADMIN_NOT_MANAGEABLE, HttpStatus.FORBIDDEN);
        }

        User target = accountGateway.getUserById(targetUserId);
        rejectIfAdminTarget(target);

        ProjectCounts counts = relationGateway.countProjects(target);
        if (counts.totalProjects() > 0) {
            throw new AppException(MSG_DELETE_HAS_PROJECTS, HttpStatus.CONFLICT);
        }

        if (relationGateway.hasRevisionRequests(targetUserId)) {
            throw new AppException(MSG_DELETE_HAS_REVISIONS, HttpStatus.CONFLICT);
        }

        // Catat log DELETE sebelum menghapus dalam transaksi yang sama;
        // jika penghapusan gagal, @Transactional melakukan rollback sehingga log ikut batal.
        String oldStatus = AccountStatus.fromActiveFlag(target.isActive()).name();
        UserStatusLog deleteLog = new UserStatusLog(
                adminUserId,
                target.getId(),
                target.getEmail(),
                target.getRole().name(),
                UserStatusAction.DELETE,
                oldStatus,
                "DELETED",
                null
        );
        statusLogRepository.saveAndFlush(deleteLog);

        try {
            accountGateway.deleteAndFlush(target);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(MSG_DELETE_HAS_RELATIONS, HttpStatus.CONFLICT);
        }
    }

    private void validatePagination(int page, int size) {
        List<ErrorDetail> errors = new ArrayList<>();
        if (page < 0) {
            errors.add(new ErrorDetail("page", "Parameter 'page' tidak boleh negatif"));
        }
        if (size < 1 || size > MAX_SIZE) {
            errors.add(new ErrorDetail("size", "Parameter 'size' harus antara 1 dan " + MAX_SIZE));
        }
        if (!errors.isEmpty()) {
            throw new AppException("Validasi parameter paginasi gagal", HttpStatus.BAD_REQUEST, errors);
        }
    }

    private Role parseOptionalRoleFilter(String roleParam) {
        if (!StringUtils.hasText(roleParam)) {
            return null;
        }
        String normalized = roleParam.trim().toUpperCase(Locale.ROOT);
        if ("UMKM".equals(normalized)) {
            return Role.UMKM;
        }
        if ("FREELANCER".equals(normalized)) {
            return Role.FREELANCER;
        }
        throw new AppException(
                "Filter peran hanya menerima UMKM atau FREELANCER",
                HttpStatus.BAD_REQUEST,
                List.of(new ErrorDetail("role", "Filter peran hanya menerima UMKM atau FREELANCER"))
        );
    }

    private AccountStatus parseOptionalStatusFilter(String statusParam) {
        if (!StringUtils.hasText(statusParam)) {
            return null;
        }
        return parseStatusValue(statusParam, "status");
    }

    private AccountStatus parseRequiredStatus(String statusParam) {
        if (!StringUtils.hasText(statusParam)) {
            throw new AppException(
                    "Status akun wajib diisi",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("status", "Status akun wajib diisi"))
            );
        }
        return parseStatusValue(statusParam, "status");
    }

    private AccountStatus parseStatusValue(String rawStatus, String fieldName) {
        String normalized = rawStatus.trim().toUpperCase(Locale.ROOT);
        if ("ACTIVE".equals(normalized)) {
            return AccountStatus.ACTIVE;
        }
        if ("INACTIVE".equals(normalized)) {
            return AccountStatus.INACTIVE;
        }
        throw new AppException(
                "Nilai status hanya menerima ACTIVE atau INACTIVE",
                HttpStatus.BAD_REQUEST,
                List.of(new ErrorDetail(fieldName, "Nilai status hanya menerima ACTIVE atau INACTIVE"))
        );
    }

    private void validateUmkmCreationFields(CreateAdminUserRequest request) {
        List<ErrorDetail> errors = new ArrayList<>();
        if (!StringUtils.hasText(request.businessName())) {
            errors.add(new ErrorDetail("businessName", "Nama usaha wajib diisi"));
        }
        if (!StringUtils.hasText(request.category())) {
            errors.add(new ErrorDetail("category", "Kategori usaha wajib diisi"));
        }
        if (request.businessScale() == null) {
            errors.add(new ErrorDetail("businessScale", "Skala usaha wajib dipilih"));
        }
        if (!errors.isEmpty()) {
            throw new AppException("Validasi input gagal", HttpStatus.BAD_REQUEST, errors);
        }
    }

    private void validateFreelancerCreationFields(CreateAdminUserRequest request) {
        List<ErrorDetail> errors = new ArrayList<>();
        if (!StringUtils.hasText(request.fullName())) {
            errors.add(new ErrorDetail("fullName", "Nama lengkap wajib diisi"));
        }
        if (!StringUtils.hasText(request.phoneNumber())) {
            errors.add(new ErrorDetail("phoneNumber", "Nomor telepon wajib diisi"));
        }
        if (!errors.isEmpty()) {
            throw new AppException("Validasi input gagal", HttpStatus.BAD_REQUEST, errors);
        }
    }

    private void rejectIfAdminTarget(User target) {
        if (target.getRole() == Role.ADMIN) {
            throw new AppException(MSG_ADMIN_NOT_MANAGEABLE, HttpStatus.FORBIDDEN);
        }
    }

    private void saveLog(
            Long adminUserId,
            User target,
            UserStatusAction action,
            String oldStatus,
            String newStatus,
            String reason
    ) {
        UserStatusLog log = new UserStatusLog(
                adminUserId,
                target.getId(),
                target.getEmail(),
                target.getRole().name(),
                action,
                oldStatus,
                newStatus,
                reason
        );
        statusLogRepository.save(log);
    }

    private AdminUserDetailResponse buildDetailResponse(User user) {
        AdminUserDetailResponse.UmkmProfileInfo umkmInfo = null;
        AdminUserDetailResponse.FreelancerProfileInfo freelancerInfo = null;
        String displayName = null;

        if (user.getRole() == Role.UMKM) {
            UmkmProfile profile = accountGateway.findUmkmProfileByUserId(user.getId()).orElse(null);
            if (profile != null) {
                displayName = profile.getBusinessName();
                umkmInfo = new AdminUserDetailResponse.UmkmProfileInfo(
                        profile.getId(),
                        profile.getBusinessName(),
                        profile.getCategory(),
                        profile.getBusinessScale(),
                        profile.getDescription(),
                        profile.getPhoneNumber(),
                        profile.getContactEmail(),
                        profile.getLogoUrl(),
                        profile.isActive()
                );
            }
        } else if (user.getRole() == Role.FREELANCER) {
            FreelancerProfile profile = accountGateway.findFreelancerProfileByUserId(user.getId()).orElse(null);
            if (profile != null) {
                displayName = profile.getFullName();
                freelancerInfo = new AdminUserDetailResponse.FreelancerProfileInfo(
                        profile.getId(),
                        profile.getFullName(),
                        profile.getPhoneNumber(),
                        profile.getBio(),
                        profile.getHeadline(),
                        profile.getCity(),
                        profile.getProvince(),
                        profile.getAvatarUrl()
                );
            }
        }

        ProjectCounts counts = relationGateway.countProjects(user);
        List<UserStatusLogResponse> logs = statusLogRepository
                .findByTargetUserIdOrderByCreatedAtDescIdDesc(user.getId())
                .stream()
                .map(UserStatusLogResponse::fromEntity)
                .toList();

        AccountStatus status = AccountStatus.fromActiveFlag(user.isActive());
        return new AdminUserDetailResponse(
                user.getId(),
                user.getEmail(),
                displayName,
                user.getRole().name(),
                status.name(),
                user.isActive(),
                counts.totalProjects(),
                counts.activeProjects(),
                umkmInfo,
                freelancerInfo,
                logs,
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    private AdminUserSummaryResponse toSummary(User user, String name) {
        AccountStatus status = AccountStatus.fromActiveFlag(user.isActive());
        LocalDateTime createdAt = user.getCreatedAt();
        LocalDateTime updatedAt = user.getUpdatedAt();
        return new AdminUserSummaryResponse(
                user.getId(),
                user.getEmail(),
                name,
                user.getRole().name(),
                status.name(),
                user.isActive(),
                createdAt,
                updatedAt
        );
    }

    private String resolveName(User user, Map<Long, String> umkmNames, Map<Long, String> freelancerNames) {
        if (user.getId() == null) {
            return null;
        }
        if (user.getRole() == Role.UMKM) {
            return umkmNames.get(user.getId());
        }
        if (user.getRole() == Role.FREELANCER) {
            return freelancerNames.get(user.getId());
        }
        return null;
    }

    private boolean matchesKeyword(AdminUserSummaryResponse summary, String keyword) {
        if (keyword == null) {
            return true;
        }
        boolean emailMatches = summary.email() != null
                && summary.email().toLowerCase(Locale.ROOT).contains(keyword);
        boolean nameMatches = summary.name() != null
                && summary.name().toLowerCase(Locale.ROOT).contains(keyword);
        return emailMatches || nameMatches;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
