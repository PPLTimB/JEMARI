package com.jemari.workapproval.controller;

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