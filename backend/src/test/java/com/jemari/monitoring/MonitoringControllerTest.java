package com.jemari.monitoring;

import com.jemari.common.dto.ErrorDetail;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.GlobalExceptionHandler;
import com.jemari.common.security.JwtAuthenticationFilter;
import com.jemari.common.security.JwtTokenProvider;
import com.jemari.common.security.SecurityConfig;
import com.jemari.monitoring.controller.MonitoringController;
import com.jemari.monitoring.dto.MonitoringItemResponse;
import com.jemari.monitoring.dto.MonitoringItemType;
import com.jemari.monitoring.dto.MonitoringListResponse;
import com.jemari.monitoring.dto.MonitoringStatus;
import com.jemari.monitoring.dto.MonitoringSummaryResponse;
import com.jemari.monitoring.service.MonitoringService;
import com.jemari.user.CustomUserDetailsService;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserPrincipal;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MonitoringController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class MonitoringControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MonitoringService monitoringService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private UserPrincipal umkmPrincipal;
    private UserPrincipal freelancerPrincipal;
    private UserPrincipal adminPrincipal;

    @BeforeEach
    void setUp() throws Exception {
        umkmPrincipal = principal(10L, "umkm@jemari.com", Role.UMKM);
        freelancerPrincipal = principal(20L, "freelancer@jemari.com", Role.FREELANCER);
        adminPrincipal = principal(30L, "admin@jemari.com", Role.ADMIN);

        doAnswer(invocation -> {
            ServletRequest request = invocation.getArgument(0);
            ServletResponse response = invocation.getArgument(1);
            FilterChain chain = invocation.getArgument(2);
            chain.doFilter(request, response);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());
    }

    private UserPrincipal principal(Long id, String email, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setPasswordHash("encoded");
        user.setRole(role);
        user.setActive(true);
        return new UserPrincipal(user);
    }

    @Test
    @DisplayName("GET /api/monitoring/summary tanpa autentikasi -> 403")
    void getSummary_Unauthenticated_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/monitoring/summary"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(monitoringService);
    }

    @Test
    @DisplayName("GET /api/monitoring tanpa autentikasi -> 403")
    void getItems_Unauthenticated_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/monitoring"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(monitoringService);
    }

    @Test
    @DisplayName("GET /api/monitoring/summary oleh FREELANCER -> 403")
    void getSummary_AsFreelancer_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/monitoring/summary")
                        .with(user(freelancerPrincipal)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(monitoringService);
    }

    @Test
    @DisplayName("GET /api/monitoring oleh ADMIN -> 403")
    void getItems_AsAdmin_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/monitoring")
                        .with(user(adminPrincipal)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(monitoringService);
    }

    @Test
    @DisplayName("GET /api/monitoring/summary oleh UMKM -> 200 dengan ApiResponse")
    void getSummary_AsUmkm_ReturnsOk() throws Exception {
        MonitoringSummaryResponse summary = new MonitoringSummaryResponse();
        summary.setTotalItems(3);
        summary.setDibukaCount(1);
        summary.setDiprosesCount(1);
        summary.setSelesaiCount(1);
        summary.setTotalApplicants(4);

        when(monitoringService.getSummary("umkm@jemari.com")).thenReturn(summary);

        mockMvc.perform(get("/api/monitoring/summary")
                        .with(user(umkmPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalItems").value(3))
                .andExpect(jsonPath("$.data.dibukaCount").value(1))
                .andExpect(jsonPath("$.data.totalApplicants").value(4));
    }

    @Test
    @DisplayName("GET /api/monitoring oleh UMKM -> 200 dengan daftar item")
    void getItems_AsUmkm_ReturnsOk() throws Exception {
        MonitoringItemResponse item = new MonitoringItemResponse();
        item.setItemType(MonitoringItemType.REQUEST);
        item.setId(101L);
        item.setTitle("Desain Kemasan Kopi");
        item.setMonitoringStatus(MonitoringStatus.DIBUKA);
        item.setMonitoringLabel("Dibuka");
        item.setProgressStep(1);
        item.setAmount(new BigDecimal("300000"));
        item.setIsActive(true);
        item.setIsOverdue(false);
        item.setTotalApplicants(2L);

        MonitoringListResponse response = new MonitoringListResponse(
                List.of(item),
                1,
                1,
                Map.of("type", "ALL", "status", "ALL", "search", "", "sort", "updated_desc")
        );

        when(monitoringService.getMonitoringItems("umkm@jemari.com", "ALL", "ALL", null, "updated_desc"))
                .thenReturn(response);

        mockMvc.perform(get("/api/monitoring")
                        .with(user(umkmPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalItems").value(1))
                .andExpect(jsonPath("$.data.items[0].itemType").value("REQUEST"))
                .andExpect(jsonPath("$.data.items[0].isActive").value(true))
                .andExpect(jsonPath("$.data.items[0].totalApplicants").value(2));
    }

    @Test
    @DisplayName("GET /api/monitoring dengan parameter query invalid -> 400 Bad Request")
    void getItems_InvalidQueryParam_ReturnsBadRequest() throws Exception {
        when(monitoringService.getMonitoringItems("umkm@jemari.com", "INVALID", "ALL", null, "updated_desc"))
                .thenThrow(new AppException(
                        "Parameter type tidak valid",
                        HttpStatus.BAD_REQUEST,
                        List.of(new ErrorDetail("type", "Nilai type tidak dikenali: INVALID"))
                ));

        mockMvc.perform(get("/api/monitoring")
                        .param("type", "INVALID")
                        .with(user(umkmPrincipal)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors[0].field").value("type"));
    }
}
