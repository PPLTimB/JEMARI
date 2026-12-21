package com.jemari.admin.user.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jemari.admin.user.dto.AdminUserDetailResponse;
import com.jemari.admin.user.dto.AdminUserPageResponse;
import com.jemari.admin.user.dto.AdminUserSummaryResponse;
import com.jemari.admin.user.dto.CreateAdminUserRequest;
import com.jemari.admin.user.dto.UpdateUserStatusRequest;
import com.jemari.admin.user.service.AdminUserService;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.GlobalExceptionHandler;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.common.security.JwtAuthenticationFilter;
import com.jemari.common.security.JwtTokenProvider;
import com.jemari.common.security.SecurityConfig;
import com.jemari.umkm.BusinessScale;
import com.jemari.user.CustomUserDetailsService;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminUserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class AdminUserControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AdminUserService adminUserService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private UserPrincipal adminPrincipal;
    private UserPrincipal umkmPrincipal;
    private UserPrincipal freelancerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = buildPrincipal(1L, "admin@jemari.com", Role.ADMIN);
        umkmPrincipal = buildPrincipal(10L, "umkm@jemari.com", Role.UMKM);
        freelancerPrincipal = buildPrincipal(20L, "freelancer@jemari.com", Role.FREELANCER);
    }

    private UserPrincipal buildPrincipal(Long id, String email, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setPasswordHash("encoded");
        user.setRole(role);
        user.setActive(true);
        return new UserPrincipal(user);
    }

    private AdminUserDetailResponse sampleDetail(Long id, boolean active) {
        return new AdminUserDetailResponse(
                id, "umkm@jemari.com", "Kopi Jaya", "UMKM",
                active ? "ACTIVE" : "INACTIVE", active,
                1L, 0L, null, null, List.of(), LocalDateTime.now(), LocalDateTime.now()
        );
    }

    @Test
    @DisplayName("ADMIN diizinkan mengakses GET /api/admin/users dan GET /api/admin/users/{id}")
    void listAndDetail_AsAdmin_Returns200() throws Exception {
        AdminUserSummaryResponse summary = new AdminUserSummaryResponse(
                10L, "umkm@jemari.com", "Kopi Jaya", "UMKM", "ACTIVE", true,
                LocalDateTime.now(), LocalDateTime.now()
        );
        when(adminUserService.listUsers("UMKM", "ACTIVE", "kopi", 0, 10))
                .thenReturn(new AdminUserPageResponse(List.of(summary), 0, 10, 1L, 1));
        when(adminUserService.getUserDetail(10L)).thenReturn(sampleDetail(10L, true));

        mockMvc.perform(get("/api/admin/users")
                        .param("role", "UMKM")
                        .param("status", "ACTIVE")
                        .param("q", "kopi")
                        .with(user(adminPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.totalElements", is(1)));

        mockMvc.perform(get("/api/admin/users/{id}", 10L)
                        .with(user(adminPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", is(10)));
    }

    @Test
    @DisplayName("Non-ADMIN dan pengguna tanpa autentikasi ditolak (403 Forbidden) pada /api/admin/users/**")
    void nonAdminAndAnonymous_ReturnForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(user(umkmPrincipal)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users").with(user(freelancerPrincipal)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/users/{id}/status", 10L)
                        .with(user(umkmPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUserStatusRequest("INACTIVE", null))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/admin/users/{id}", 10L).with(user(freelancerPrincipal)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Guard internal controller menolak non-ADMIN (403) dan principal kosong (401)")
    void directControllerGuard() {
        AdminUserController controller = new AdminUserController(adminUserService);

        AppException nonAdminEx = assertThrows(AppException.class,
                () -> controller.listUsers(null, null, null, 0, 10, umkmPrincipal));
        assertEquals(HttpStatus.FORBIDDEN, nonAdminEx.getStatus());

        AppException unauthEx = assertThrows(AppException.class,
                () -> controller.deleteUser(10L, null));
        assertEquals(HttpStatus.UNAUTHORIZED, unauthEx.getStatus());

        verifyNoInteractions(adminUserService);
    }

    @Test
    @DisplayName("POST /api/admin/users valid mengembalikan 201 Created dan input invalid mengembalikan 400")
    void createUser_CreatedAndValidationError() throws Exception {
        CreateAdminUserRequest validReq = new CreateAdminUserRequest(
                "baru@jemari.com", "password123", Role.UMKM,
                "Toko Maju", "Kuliner", BusinessScale.MIKRO, null, "08123", null,
                null, null, null, null, null, null, null
        );
        when(adminUserService.createUser(eq(1L), any(CreateAdminUserRequest.class)))
                .thenReturn(sampleDetail(50L, true));

        mockMvc.perform(post("/api/admin/users")
                        .with(user(adminPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", is(50)));

        CreateAdminUserRequest invalidReq = new CreateAdminUserRequest(
                "bukan-email", "123", null,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null
        );
        mockMvc.perform(post("/api/admin/users")
                        .with(user(adminPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Validasi input gagal")));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/status dan DELETE menangani 200, 400, 403, 404, 409")
    void updateStatusAndDelete_Responses() throws Exception {
        when(adminUserService.updateUserStatus(eq(1L), eq(10L), any(UpdateUserStatusRequest.class)))
                .thenReturn(sampleDetail(10L, false));

        mockMvc.perform(patch("/api/admin/users/{id}/status", 10L)
                        .with(user(adminPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUserStatusRequest("INACTIVE", "Pelanggaran"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.active", is(false)));

        mockMvc.perform(patch("/api/admin/users/{id}/status", 10L)
                        .with(user(adminPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUserStatusRequest("  ", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("status")));

        when(adminUserService.updateUserStatus(eq(1L), eq(1L), any(UpdateUserStatusRequest.class)))
                .thenThrow(new AppException("Akun admin tidak dapat dinonaktifkan secara mandiri", HttpStatus.FORBIDDEN));
        mockMvc.perform(patch("/api/admin/users/{id}/status", 1L)
                        .with(user(adminPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUserStatusRequest("INACTIVE", null))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("Akun admin tidak dapat dinonaktifkan secara mandiri")));

        when(adminUserService.updateUserStatus(eq(1L), eq(11L), any(UpdateUserStatusRequest.class)))
                .thenThrow(new AppException("Akun masih terikat dengan proyek aktif", HttpStatus.CONFLICT));
        mockMvc.perform(patch("/api/admin/users/{id}/status", 11L)
                        .with(user(adminPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUserStatusRequest("INACTIVE", null))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Akun masih terikat dengan proyek aktif")));

        when(adminUserService.getUserDetail(999L))
                .thenThrow(new ResourceNotFoundException("User tidak ditemukan"));
        mockMvc.perform(get("/api/admin/users/{id}", 999L).with(user(adminPrincipal)))
                .andExpect(status().isNotFound());

        doNothing().when(adminUserService).deleteUser(1L, 12L);
        mockMvc.perform(delete("/api/admin/users/{id}", 12L).with(user(adminPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));
    }
}
