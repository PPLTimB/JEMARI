package com.jemari.review.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jemari.common.exception.GlobalExceptionHandler;
import com.jemari.common.security.JwtAuthenticationFilter;
import com.jemari.common.security.JwtTokenProvider;
import com.jemari.common.security.SecurityConfig;
import com.jemari.review.dto.CreateProjectReviewRequest;
import com.jemari.review.dto.FreelancerReviewsResponse;
import com.jemari.review.dto.ProjectReviewResponse;
import com.jemari.review.dto.ProjectReviewStatusResponse;
import com.jemari.review.dto.UpdateProjectReviewRequest;
import com.jemari.review.service.ProjectReviewService;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProjectReviewController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class ProjectReviewControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProjectReviewService projectReviewService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private UserPrincipal umkmPrincipal;
    private UserPrincipal freelancerPrincipal;
    private UserPrincipal adminPrincipal;

    @BeforeEach
    void setUp() {
        umkmPrincipal = buildPrincipal(10L, "umkm@jemari.com", Role.UMKM);
        freelancerPrincipal = buildPrincipal(20L, "freelancer@jemari.com", Role.FREELANCER);
        adminPrincipal = buildPrincipal(30L, "admin@jemari.com", Role.ADMIN);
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

    @Test
    @DisplayName("Permintaan tanpa login ditolak SecurityConfig pada endpoint ulasan")
    void unauthenticatedRequestsRejected() throws Exception {
        mockMvc.perform(get("/api/reviews/freelancer/200"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/umkm/projects/100/reviews"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(projectReviewService);
    }

    @Test
    @DisplayName("Role selain UMKM ditolak 403 saat mengelola ulasan proyek")
    void nonUmkmRoleForbiddenOnWriteEndpoints() throws Exception {
        CreateProjectReviewRequest payload = new CreateProjectReviewRequest(5, "Bagus");

        mockMvc.perform(post("/api/umkm/projects/100/reviews")
                        .with(user(freelancerPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/umkm/reviews/500")
                        .with(user(adminPrincipal)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(projectReviewService);
    }

    @Test
    @DisplayName("UMKM dapat membuat, melihat status proyek, mengubah, dan menghapus ulasan")
    void umkmCrudEndpointsSucceed() throws Exception {
        ProjectReviewResponse sample = new ProjectReviewResponse(
                500L, 100L, 10L, 20L, 200L, 5, "Sangat baik",
                LocalDateTime.now(), LocalDateTime.now()
        );

        when(projectReviewService.createReview(eq(100L), eq(10L), any(CreateProjectReviewRequest.class)))
                .thenReturn(sample);
        when(projectReviewService.getReviewByProject(100L, 10L))
                .thenReturn(new ProjectReviewStatusResponse(100L, true, sample));
        when(projectReviewService.updateReview(eq(500L), eq(10L), any(UpdateProjectReviewRequest.class)))
                .thenReturn(sample);

        mockMvc.perform(post("/api/umkm/projects/100/reviews")
                        .with(user(umkmPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProjectReviewRequest(5, "Sangat baik"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", is(500)));

        mockMvc.perform(get("/api/umkm/projects/100/reviews")
                        .with(user(umkmPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewed", is(true)));

        mockMvc.perform(put("/api/umkm/reviews/500")
                        .with(user(umkmPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateProjectReviewRequest(5, "Sangat baik"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        mockMvc.perform(delete("/api/umkm/reviews/500")
                        .with(user(umkmPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));
    }

    @Test
    @DisplayName("Validasi Jakarta menolak rating tidak dipilih dan ulasan kosong dengan 400")
    void validationErrorsReturn400() throws Exception {
        mockMvc.perform(post("/api/umkm/projects/100/reviews")
                        .with(user(umkmPrincipal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":null,\"comment\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Validasi input gagal")));

        verifyNoInteractions(projectReviewService);
    }

    @Test
    @DisplayName("User login (UMKM dan FREELANCER) dapat melihat ulasan dan rata-rata rating freelancer")
    void authenticatedUsersCanReadFreelancerReviews() throws Exception {
        FreelancerReviewsResponse summary = new FreelancerReviewsResponse(200L, 4.5, 2L, List.of());
        when(projectReviewService.getReviewsByFreelancer(200L)).thenReturn(summary);

        mockMvc.perform(get("/api/reviews/freelancer/200").with(user(umkmPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.averageRating", is(4.5)))
                .andExpect(jsonPath("$.data.totalReviews", is(2)));

        mockMvc.perform(get("/api/reviews/freelancer/200").with(user(freelancerPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.freelancerProfileId", is(200)));
    }
}
