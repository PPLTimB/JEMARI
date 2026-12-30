package com.jemari.workapproval.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserPrincipal;
import com.jemari.workapproval.dto.CreateWorkApprovalRequest;
import com.jemari.workapproval.dto.WorkApprovalResponse;
import com.jemari.workapproval.port.WorkApprovalPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.jemari.common.security.JwtAuthenticationFilter;
import com.jemari.common.security.JwtTokenProvider;
import com.jemari.common.security.SecurityConfig;
import com.jemari.user.CustomUserDetailsService;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserPrincipal;
import com.jemari.workapproval.dto.WorkApprovalResponse;
import com.jemari.workapproval.port.WorkApprovalPort;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain JUnit 5 unit test (tanpa @WebMvcTest / Spring TestContext / Mockito)
 * untuk {@link WorkApprovalController} agar aman di JDK 27.
 *
 * <p>Service disimulasikan dengan stub manual yang mengimplementasikan
 * {@link WorkApprovalPort}. Pengujian {@code @PreAuthorize("hasRole('UMKM')")}
 * -> 403 (role bukan UMKM & tanpa token) diverifikasi manual atau di
 * environment JDK 21 atau via Selenium.
 */
class WorkApprovalControllerTest {

    private static final Long PROJECT_ID = 1L;
    private static final Long UMKM_USER_ID = 10L;

    private static class StubWorkApprovalPort implements WorkApprovalPort {

        WorkApprovalResponse responseToReturn;
        RuntimeException exceptionToThrow;
        boolean approveCalled;
        Long lastApproveProjectId;
        Long lastApproveUserId;
        String lastApproveNote;

        @Override
        public WorkApprovalResponse approve(Long projectId, Long userId, String note) {
            approveCalled = true;
            lastApproveProjectId = projectId;
            lastApproveUserId = userId;
            lastApproveNote = note;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return responseToReturn;
        }

        @Override
        public WorkApprovalResponse getByProjectId(Long projectId, Long userId, boolean isAdmin) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return responseToReturn;
        }
    }

    private UserPrincipal umkmPrincipal() {
        User user = new User();
        user.setId(UMKM_USER_ID);
        user.setEmail("umkm@jemari.com");
        user.setPasswordHash("encoded");
        user.setRole(Role.UMKM);
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkApprovalController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class WorkApprovalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WorkApprovalPort workApprovalPort;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private UserPrincipal umkmPrincipal;
    private UserPrincipal freelancerPrincipal;

    @BeforeEach
    void setUp() throws Exception {
        umkmPrincipal = principal(10L, Role.UMKM);
        freelancerPrincipal = principal(20L, Role.FREELANCER);

        doAnswer(invocation -> {
            ServletRequest request = invocation.getArgument(0);
            ServletResponse response = invocation.getArgument(1);
            FilterChain chain = invocation.getArgument(2);
            chain.doFilter(request, response);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());
    }

    private UserPrincipal principal(Long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail("user" + id + "@jemari.com");
        user.setPasswordHash("encoded");
        user.setRole(role);
        user.setActive(true);
        return new UserPrincipal(user);
    }

    private WorkApprovalResponse successResponse() {
        WorkApprovalResponse response = new WorkApprovalResponse();
        response.setProjectId(PROJECT_ID);
        response.setStatus("SELESAI");
        response.setApprovedAt(LocalDateTime.now());
        response.setAmountReleased(new BigDecimal("1500000.00"));
        return response;
    }

    private WorkApprovalController controller(StubWorkApprovalPort stub) {
        return new WorkApprovalController(stub);
    }

    @Test
    @DisplayName("Happy path: UMKM memanggil approve -> 201 Created dengan struktur ApiResponse")
    void approve_HappyPath_Returns201WithApiResponse() {
        StubWorkApprovalPort stub = new StubWorkApprovalPort();
        stub.responseToReturn = successResponse();

        WorkApprovalController ctrl = controller(stub);
        CreateWorkApprovalRequest request = new CreateWorkApprovalRequest();
        request.setProjectId(PROJECT_ID);
        request.setNote("catatan");

        ResponseEntity<ApiResponse<WorkApprovalResponse>> response =
                ctrl.approve(request, umkmPrincipal());

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertEquals("Persetujuan work approval berhasil", response.getBody().getMessage());
        assertNotNull(response.getBody().getData());
        assertEquals(PROJECT_ID, response.getBody().getData().getProjectId());
        assertEquals("SELESAI", response.getBody().getData().getStatus());
        assertNotNull(response.getBody().getData().getAmountReleased());
        assertNotNull(response.getBody().getData().getApprovedAt());

        assertEquals(true, stub.approveCalled);
        assertEquals(PROJECT_ID, stub.lastApproveProjectId);
        assertEquals(UMKM_USER_ID, stub.lastApproveUserId);
        assertEquals("catatan", stub.lastApproveNote);
    }

    @Test
    @DisplayName("Exception dari service diteruskan keluar")
    void approve_ServiceThrows_ExceptionPropagates() {
        StubWorkApprovalPort stub = new StubWorkApprovalPort();
        stub.exceptionToThrow = new RuntimeException("Service error");

        WorkApprovalController ctrl = controller(stub);
        CreateWorkApprovalRequest request = new CreateWorkApprovalRequest();
        request.setProjectId(PROJECT_ID);
        request.setNote("catatan");

        assertThrows(RuntimeException.class,
                () -> ctrl.approve(request, umkmPrincipal()));
    @Test
    @DisplayName("POST /api/work-approvals dengan role bukan UMKM (FREELANCER) -> 403")
    void approve_AsNonUmkmRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/work-approvals")
                        .with(user(freelancerPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":1,\"note\":\"catatan\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(workApprovalPort);
    }

    @Test
    @DisplayName("POST /api/work-approvals tanpa token -> 403")
    void approve_WithoutToken_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/work-approvals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":1,\"note\":\"catatan\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(workApprovalPort);
    }

    @Test
    @DisplayName("POST /api/work-approvals dengan role UMKM valid -> 201 dan struktur ApiResponse")
    void approve_AsUmkm_Returns201WithApiResponse() throws Exception {
        WorkApprovalResponse response = new WorkApprovalResponse(
                1L,
                "SELESAI",
                LocalDateTime.now(),
                new BigDecimal("1500000.00"));
        when(workApprovalPort.approve(1L, 10L, "catatan")).thenReturn(response);

        mockMvc.perform(post("/api/work-approvals")
                        .with(user(umkmPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":1,\"note\":\"catatan\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Persetujuan work approval berhasil"))
                .andExpect(jsonPath("$.data.projectId").value(1))
                .andExpect(jsonPath("$.data.status").value("SELESAI"))
                .andExpect(jsonPath("$.data.amountReleased").isNumber())
                .andExpect(content().string(containsString("1500000.00")))
                .andExpect(jsonPath("$.data.approvedAt").isNotEmpty());

        verify(workApprovalPort).approve(1L, 10L, "catatan");
    }
}