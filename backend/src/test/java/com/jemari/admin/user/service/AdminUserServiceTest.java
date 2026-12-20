package com.jemari.admin.user.service;

import com.jemari.admin.user.dto.AdminUserDetailResponse;
import com.jemari.admin.user.dto.AdminUserPageResponse;
import com.jemari.admin.user.dto.CreateAdminUserRequest;
import com.jemari.admin.user.dto.UpdateUserStatusRequest;
import com.jemari.admin.user.entity.UserStatusAction;
import com.jemari.admin.user.entity.UserStatusLog;
import com.jemari.admin.user.gateway.AdminUserAccountGateway;
import com.jemari.admin.user.gateway.AdminUserRelationGateway;
import com.jemari.admin.user.gateway.AdminUserRelationGateway.ProjectCounts;
import com.jemari.admin.user.repository.UserStatusLogRepository;
import com.jemari.auth.dto.RegisterRequest;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.dto.FreelancerProfileRequest;
import com.jemari.umkm.BusinessScale;
import com.jemari.umkm.UmkmProfile;
import com.jemari.user.Role;
import com.jemari.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private AdminUserAccountGateway accountGateway;

    @Mock
    private AdminUserRelationGateway relationGateway;

    @Mock
    private UserStatusLogRepository statusLogRepository;

    private AdminUserService service;

    private static final Long ADMIN_ID = 1L;

    @BeforeEach
    void setUp() {
        service = new AdminUserService(accountGateway, relationGateway, statusLogRepository);
    }

    private User buildUser(Long id, String email, Role role, boolean active, LocalDateTime createdAt) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setPasswordHash("hashed");
        user.setRole(role);
        user.setActive(active);
        setField(user, "createdAt", createdAt);
        setField(user, "updatedAt", createdAt);
        return user;
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @DisplayName("listUsers menyembunyikan ADMIN, mengurutkan createdAt terbaru, dan memfilter role/status/keyword")
    void listUsers_FiltersSortsAndExcludesAdmin() {
        User admin = buildUser(1L, "admin@jemari.com", Role.ADMIN, true, LocalDateTime.of(2026, 5, 1, 10, 0));
        User umkmOld = buildUser(2L, "kopi@umkm.com", Role.UMKM, true, LocalDateTime.of(2026, 4, 1, 10, 0));
        User freelancerNew = buildUser(3L, "budi@freelance.com", Role.FREELANCER, false, LocalDateTime.of(2026, 5, 10, 10, 0));
        User umkmNew = buildUser(4L, "roti@umkm.com", Role.UMKM, true, LocalDateTime.of(2026, 5, 5, 10, 0));

        when(accountGateway.findAllUsers()).thenReturn(List.of(admin, umkmOld, freelancerNew, umkmNew));
        when(accountGateway.findAllUmkmNamesByUserId()).thenReturn(Map.of(2L, "Kopi Nusantara", 4L, "Roti Sejahtera"));
        when(accountGateway.findAllFreelancerNamesByUserId()).thenReturn(Map.of(3L, "Budi Desainer"));

        AdminUserPageResponse allManaged = service.listUsers(null, null, null, 0, 2);
        assertEquals(3L, allManaged.totalElements());
        assertEquals(2, allManaged.totalPages());
        assertEquals(2, allManaged.content().size());
        assertEquals(3L, allManaged.content().get(0).id());
        assertEquals(4L, allManaged.content().get(1).id());

        AdminUserPageResponse filteredByRoleAndStatus = service.listUsers("UMKM", "ACTIVE", "kopi", 0, 10);
        assertEquals(1L, filteredByRoleAndStatus.totalElements());
        assertEquals("Kopi Nusantara", filteredByRoleAndStatus.content().get(0).name());

        AdminUserPageResponse filteredByProfileName = service.listUsers("FREELANCER", "INACTIVE", "desainer", 0, 10);
        assertEquals(1L, filteredByProfileName.totalElements());
        assertEquals("budi@freelance.com", filteredByProfileName.content().get(0).email());
    }

    @Test
    @DisplayName("listUsers menolak filter role ADMIN, status tidak valid, dan ukuran halaman > 100")
    void listUsers_InvalidParameters_Throws400() {
        AppException adminRoleEx = assertThrows(AppException.class,
                () -> service.listUsers("ADMIN", null, null, 0, 10));
        assertEquals(HttpStatus.BAD_REQUEST, adminRoleEx.getStatus());

        AppException statusEx = assertThrows(AppException.class,
                () -> service.listUsers(null, "DELETED", null, 0, 10));
        assertEquals(HttpStatus.BAD_REQUEST, statusEx.getStatus());

        AppException sizeEx = assertThrows(AppException.class,
                () -> service.listUsers(null, null, null, 0, 101));
        assertEquals(HttpStatus.BAD_REQUEST, sizeEx.getStatus());

        AppException pageEx = assertThrows(AppException.class,
                () -> service.listUsers(null, null, null, -1, 10));
        assertEquals(HttpStatus.BAD_REQUEST, pageEx.getStatus());
    }

    @Test
    @DisplayName("getUserDetail mengembalikan profil UMKM, hitungan proyek, dan histori log")
    void getUserDetail_Umkm_ReturnsDetail() {
        User umkm = buildUser(10L, "umkm@jemari.com", Role.UMKM, true, LocalDateTime.now());
        UmkmProfile profile = new UmkmProfile();
        profile.setUser(umkm);
        profile.setBusinessName("Batik Indah");
        profile.setCategory("Fashion");
        profile.setBusinessScale(BusinessScale.KECIL);
        profile.setActive(true);

        UserStatusLog log = new UserStatusLog(ADMIN_ID, 10L, "umkm@jemari.com", "UMKM",
                UserStatusAction.CREATE, null, "ACTIVE", "Dibuat admin");

        when(accountGateway.getUserById(10L)).thenReturn(umkm);
        when(accountGateway.findUmkmProfileByUserId(10L)).thenReturn(Optional.of(profile));
        when(relationGateway.countProjects(umkm)).thenReturn(new ProjectCounts(3, 1));
        when(statusLogRepository.findByTargetUserIdOrderByCreatedAtDescIdDesc(10L)).thenReturn(List.of(log));

        AdminUserDetailResponse detail = service.getUserDetail(10L);
        assertEquals("Batik Indah", detail.name());
        assertEquals(3L, detail.totalProjects());
        assertEquals(1L, detail.activeProjects());
        assertNotNull(detail.umkmProfile());
        assertNull(detail.freelancerProfile());
        assertEquals(1, detail.statusLogs().size());
    }

    @Test
    @DisplayName("getUserDetail menolak target akun ADMIN (403) dan meneruskan 404 bila tidak ditemukan")
    void getUserDetail_AdminOrNotFound() {
        User otherAdmin = buildUser(2L, "admin2@jemari.com", Role.ADMIN, true, LocalDateTime.now());
        when(accountGateway.getUserById(2L)).thenReturn(otherAdmin);
        when(accountGateway.getUserById(999L)).thenThrow(new ResourceNotFoundException("User tidak ditemukan"));

        AppException adminEx = assertThrows(AppException.class, () -> service.getUserDetail(2L));
        assertEquals(HttpStatus.FORBIDDEN, adminEx.getStatus());
        assertEquals(AdminUserService.MSG_ADMIN_NOT_MANAGEABLE, adminEx.getMessage());

        assertThrows(ResourceNotFoundException.class, () -> service.getUserDetail(999L));
    }

    @Test
    @DisplayName("createUser UMKM memanggil AuthService gateway tanpa nilai default karangan dan mencatat log CREATE")
    void createUser_Umkm_Success() {
        CreateAdminUserRequest request = new CreateAdminUserRequest(
                "baru@umkm.com", "password123", Role.UMKM,
                "Keripik Sari", "Kuliner", BusinessScale.MIKRO, "Enak", "08123", "kontak@umkm.com",
                null, null, null, null, null, null, "Registrasi dibantu admin"
        );
        User saved = buildUser(20L, "baru@umkm.com", Role.UMKM, true, LocalDateTime.now());

        when(accountGateway.registerUmkm(any(RegisterRequest.class))).thenReturn(saved);
        when(relationGateway.countProjects(saved)).thenReturn(new ProjectCounts(0, 0));
        when(statusLogRepository.findByTargetUserIdOrderByCreatedAtDescIdDesc(20L)).thenReturn(List.of());

        AdminUserDetailResponse response = service.createUser(ADMIN_ID, request);

        assertEquals(20L, response.id());
        ArgumentCaptor<RegisterRequest> regCaptor = ArgumentCaptor.forClass(RegisterRequest.class);
        verify(accountGateway).registerUmkm(regCaptor.capture());
        assertEquals("Keripik Sari", regCaptor.getValue().getBusinessName());
        assertEquals("Kuliner", regCaptor.getValue().getCategory());
        assertEquals(BusinessScale.MIKRO, regCaptor.getValue().getBusinessScale());

        ArgumentCaptor<UserStatusLog> logCaptor = ArgumentCaptor.forClass(UserStatusLog.class);
        verify(statusLogRepository).save(logCaptor.capture());
        assertEquals(UserStatusAction.CREATE, logCaptor.getValue().getAction());
        assertNull(logCaptor.getValue().getOldStatus());
        assertEquals("ACTIVE", logCaptor.getValue().getNewStatus());
        assertEquals("baru@umkm.com", logCaptor.getValue().getTargetEmail());
        assertEquals("UMKM", logCaptor.getValue().getTargetRole());
    }

    @Test
    @DisplayName("createUser FREELANCER membuat user + profil lewat gateway dan menolak email duplikat (409)")
    void createUser_Freelancer_SuccessAndDuplicateConflict() {
        CreateAdminUserRequest request = new CreateAdminUserRequest(
                "fl@jemari.com", "password123", Role.FREELANCER,
                null, null, null, null, "0812345678", null,
                "Siti Desainer", "Bio singkat", "UI/UX", "Bandung", "Jawa Barat", null, null
        );
        User saved = buildUser(30L, "fl@jemari.com", Role.FREELANCER, true, LocalDateTime.now());
        FreelancerProfile profile = new FreelancerProfile(saved, "Siti Desainer");

        when(accountGateway.existsByEmail("fl@jemari.com")).thenReturn(false);
        when(accountGateway.createFreelancer(eq("fl@jemari.com"), eq("password123"), any(FreelancerProfileRequest.class)))
                .thenReturn(saved);
        when(accountGateway.findFreelancerProfileByUserId(30L)).thenReturn(Optional.of(profile));
        when(relationGateway.countProjects(saved)).thenReturn(new ProjectCounts(0, 0));
        when(statusLogRepository.findByTargetUserIdOrderByCreatedAtDescIdDesc(30L)).thenReturn(List.of());

        AdminUserDetailResponse response = service.createUser(ADMIN_ID, request);
        assertEquals("Siti Desainer", response.name());
        verify(statusLogRepository).save(any(UserStatusLog.class));

        when(accountGateway.existsByEmail("fl@jemari.com")).thenReturn(true);
        AppException dupEx = assertThrows(AppException.class, () -> service.createUser(ADMIN_ID, request));
        assertEquals(HttpStatus.CONFLICT, dupEx.getStatus());
    }

    @Test
    @DisplayName("createUser menolak role ADMIN dan field wajib profil yang kosong (400)")
    void createUser_ValidationFailures_Throws400() {
        CreateAdminUserRequest adminReq = new CreateAdminUserRequest(
                "a@b.com", "password123", Role.ADMIN,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null
        );
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(AppException.class, () -> service.createUser(ADMIN_ID, adminReq)).getStatus());

        CreateAdminUserRequest incompleteUmkm = new CreateAdminUserRequest(
                "u@b.com", "password123", Role.UMKM,
                " ", null, null, null, null, null,
                null, null, null, null, null, null, null
        );
        AppException umkmEx = assertThrows(AppException.class, () -> service.createUser(ADMIN_ID, incompleteUmkm));
        assertEquals(HttpStatus.BAD_REQUEST, umkmEx.getStatus());
        assertEquals(3, umkmEx.getErrors().size());

        CreateAdminUserRequest incompleteFreelancer = new CreateAdminUserRequest(
                "f@b.com", "password123", Role.FREELANCER,
                null, null, null, null, "", null,
                "", null, null, null, null, null, null
        );
        AppException flEx = assertThrows(AppException.class, () -> service.createUser(ADMIN_ID, incompleteFreelancer));
        assertEquals(HttpStatus.BAD_REQUEST, flEx.getStatus());
        assertEquals(2, flEx.getErrors().size());
    }

    @Test
    @DisplayName("updateUserStatus mengecek diri sendiri terlebih dahulu (403) tanpa memanggil gateway")
    void updateUserStatus_SelfDeactivate_Returns403First() {
        AppException ex = assertThrows(AppException.class,
                () -> service.updateUserStatus(ADMIN_ID, ADMIN_ID, new UpdateUserStatusRequest("INACTIVE", "tes")));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertEquals(AdminUserService.MSG_SELF_DEACTIVATE, ex.getMessage());
        verifyNoInteractions(accountGateway, relationGateway, statusLogRepository);
    }

    @Test
    @DisplayName("updateUserStatus menolak target ADMIN lain sebelum memeriksa proyek (403)")
    void updateUserStatus_OtherAdmin_Returns403BeforeProjects() {
        User otherAdmin = buildUser(2L, "admin2@jemari.com", Role.ADMIN, true, LocalDateTime.now());
        when(accountGateway.getUserById(2L)).thenReturn(otherAdmin);

        AppException ex = assertThrows(AppException.class,
                () -> service.updateUserStatus(ADMIN_ID, 2L, new UpdateUserStatusRequest("INACTIVE", null)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertEquals(AdminUserService.MSG_ADMIN_NOT_MANAGEABLE, ex.getMessage());
        verifyNoInteractions(relationGateway, statusLogRepository);
    }

    @Test
    @DisplayName("updateUserStatus menolak penonaktifan bila akun masih punya proyek aktif (409)")
    void updateUserStatus_ActiveProjects_Returns409() {
        User umkm = buildUser(10L, "umkm@jemari.com", Role.UMKM, true, LocalDateTime.now());
        when(accountGateway.getUserById(10L)).thenReturn(umkm);
        when(relationGateway.countProjects(umkm)).thenReturn(new ProjectCounts(2, 1));

        AppException ex = assertThrows(AppException.class,
                () -> service.updateUserStatus(ADMIN_ID, 10L, new UpdateUserStatusRequest("INACTIVE", "pelanggaran")));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals(AdminUserService.MSG_ACTIVE_PROJECT_EXISTS, ex.getMessage());
        verify(accountGateway, never()).deactivate(any());
        verifyNoInteractions(statusLogRepository);
    }

    @Test
    @DisplayName("updateUserStatus menonaktifkan dan mengaktifkan akun serta mencatat log")
    void updateUserStatus_DeactivateAndActivate_Success() {
        User freelancer = buildUser(15L, "fl@jemari.com", Role.FREELANCER, true, LocalDateTime.now());
        when(accountGateway.getUserById(15L)).thenReturn(freelancer);
        when(relationGateway.countProjects(freelancer)).thenReturn(new ProjectCounts(2, 0));
        when(statusLogRepository.findByTargetUserIdOrderByCreatedAtDescIdDesc(15L)).thenReturn(List.of());

        AdminUserDetailResponse deactivated = service.updateUserStatus(
                ADMIN_ID, 15L, new UpdateUserStatusRequest("INACTIVE", "Laporan spam"));
        assertFalse(deactivated.active());
        assertEquals("INACTIVE", deactivated.status());
        verify(accountGateway).deactivate(15L);

        ArgumentCaptor<UserStatusLog> logCaptor = ArgumentCaptor.forClass(UserStatusLog.class);
        verify(statusLogRepository).save(logCaptor.capture());
        assertEquals(UserStatusAction.DEACTIVATE, logCaptor.getValue().getAction());
        assertEquals("ACTIVE", logCaptor.getValue().getOldStatus());
        assertEquals("INACTIVE", logCaptor.getValue().getNewStatus());
        assertEquals("Laporan spam", logCaptor.getValue().getReason());

        AdminUserDetailResponse activated = service.updateUserStatus(
                ADMIN_ID, 15L, new UpdateUserStatusRequest("ACTIVE", "Sudah klarifikasi"));
        assertTrue(activated.active());
        assertEquals("ACTIVE", activated.status());
        verify(accountGateway).activate(15L);
    }

    @Test
    @DisplayName("updateUserStatus menolak perubahan ke status yang sama (409)")
    void updateUserStatus_SameStatus_Returns409() {
        User user = buildUser(15L, "fl@jemari.com", Role.FREELANCER, true, LocalDateTime.now());
        when(accountGateway.getUserById(15L)).thenReturn(user);

        AppException ex = assertThrows(AppException.class,
                () -> service.updateUserStatus(ADMIN_ID, 15L, new UpdateUserStatusRequest("ACTIVE", null)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("deleteUser menolak diri sendiri dan ADMIN lain dengan 403")
    void deleteUser_SelfOrOtherAdmin_Returns403() {
        AppException selfEx = assertThrows(AppException.class, () -> service.deleteUser(ADMIN_ID, ADMIN_ID));
        assertEquals(HttpStatus.FORBIDDEN, selfEx.getStatus());
        assertEquals(AdminUserService.MSG_ADMIN_NOT_MANAGEABLE, selfEx.getMessage());

        User otherAdmin = buildUser(2L, "admin2@jemari.com", Role.ADMIN, true, LocalDateTime.now());
        when(accountGateway.getUserById(2L)).thenReturn(otherAdmin);
        AppException adminEx = assertThrows(AppException.class, () -> service.deleteUser(ADMIN_ID, 2L));
        assertEquals(HttpStatus.FORBIDDEN, adminEx.getStatus());
        assertEquals(AdminUserService.MSG_ADMIN_NOT_MANAGEABLE, adminEx.getMessage());
        verifyNoInteractions(relationGateway, statusLogRepository);
    }

    @Test
    @DisplayName("deleteUser menolak akun yang memiliki proyek atau revision_requests dengan 409")
    void deleteUser_HasProjectsOrRevisions_Returns409() {
        User user = buildUser(12L, "u@jemari.com", Role.UMKM, true, LocalDateTime.now());
        when(accountGateway.getUserById(12L)).thenReturn(user);
        when(relationGateway.countProjects(user)).thenReturn(new ProjectCounts(1, 0));

        AppException projectEx = assertThrows(AppException.class, () -> service.deleteUser(ADMIN_ID, 12L));
        assertEquals(HttpStatus.CONFLICT, projectEx.getStatus());
        assertEquals(AdminUserService.MSG_DELETE_HAS_PROJECTS, projectEx.getMessage());

        when(relationGateway.countProjects(user)).thenReturn(new ProjectCounts(0, 0));
        when(relationGateway.hasRevisionRequests(12L)).thenReturn(true);

        AppException revEx = assertThrows(AppException.class, () -> service.deleteUser(ADMIN_ID, 12L));
        assertEquals(HttpStatus.CONFLICT, revEx.getStatus());
        assertEquals(AdminUserService.MSG_DELETE_HAS_REVISIONS, revEx.getMessage());

        verify(statusLogRepository, never()).saveAndFlush(any());
        verify(accountGateway, never()).deleteAndFlush(any());
    }

    @Test
    @DisplayName("deleteUser mencatat log DELETE sebelum menghapus dan mengubah DataIntegrityViolationException menjadi 409")
    void deleteUser_LogsBeforeDeleteAndHandlesIntegrityViolation() {
        User cleanUser = buildUser(18L, "clean@jemari.com", Role.FREELANCER, false, LocalDateTime.now());
        when(accountGateway.getUserById(18L)).thenReturn(cleanUser);
        when(relationGateway.countProjects(cleanUser)).thenReturn(new ProjectCounts(0, 0));
        when(relationGateway.hasRevisionRequests(18L)).thenReturn(false);

        service.deleteUser(ADMIN_ID, 18L);

        InOrder order = inOrder(statusLogRepository, accountGateway);
        ArgumentCaptor<UserStatusLog> logCaptor = ArgumentCaptor.forClass(UserStatusLog.class);
        order.verify(statusLogRepository).saveAndFlush(logCaptor.capture());
        order.verify(accountGateway).deleteAndFlush(cleanUser);

        assertEquals(UserStatusAction.DELETE, logCaptor.getValue().getAction());
        assertEquals(18L, logCaptor.getValue().getTargetUserId());
        assertEquals("clean@jemari.com", logCaptor.getValue().getTargetEmail());
        assertEquals("FREELANCER", logCaptor.getValue().getTargetRole());
        assertEquals("INACTIVE", logCaptor.getValue().getOldStatus());
        assertEquals("DELETED", logCaptor.getValue().getNewStatus());

        doThrow(new DataIntegrityViolationException("FK constraint"))
                .when(accountGateway).deleteAndFlush(cleanUser);
        AppException conflictEx = assertThrows(AppException.class, () -> service.deleteUser(ADMIN_ID, 18L));
        assertEquals(HttpStatus.CONFLICT, conflictEx.getStatus());
        assertEquals(AdminUserService.MSG_DELETE_HAS_RELATIONS, conflictEx.getMessage());
    }
}
