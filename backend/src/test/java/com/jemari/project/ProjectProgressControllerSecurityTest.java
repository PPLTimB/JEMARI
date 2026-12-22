package com.jemari.project;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jemari.common.exception.GlobalExceptionHandler;
import com.jemari.common.security.JwtAuthenticationFilter;
import com.jemari.common.security.JwtTokenProvider;
import com.jemari.common.security.SecurityConfig;
import com.jemari.project.dto.CreateProgressNoteRequest;
import com.jemari.project.dto.ProgressNoteResponse;
import com.jemari.project.dto.ProjectSummaryResponse;
import com.jemari.project.dto.UpdateProgressNoteRequest;
import com.jemari.user.CustomUserDetailsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {ProjectProgressController.class, FreelancerProjectController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class ProjectProgressControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProjectProgressService projectProgressService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private ProgressNoteResponse sampleNote() {
        return new ProgressNoteResponse(
                10L,
                1L,
                5L,
                "Budi Santoso",
                "Sketsa Awal",
                "Membuat 3 pilihan sketsa logo.",
                40,
                "https://example.com/sketsa.png",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    private ProjectSummaryResponse sampleProjectSummary() {
        ProjectSummaryResponse summary = new ProjectSummaryResponse();
        summary.setId(1L);
        summary.setUmkmBusinessName("Kopi Nusantara");
        summary.setServicePackageTitle("Desain Logo");
        summary.setServicePackageCategory("Desain Grafis");
        summary.setFreelancerName("Budi Santoso");
        summary.setPrice(new BigDecimal("500000.00"));
        summary.setStatus(ProjectStatus.BERJALAN);
        summary.setProgressCount(1L);
        summary.setLatestProgressPercentage(40);
        summary.setLatestProgressTitle("Sketsa Awal");
        return summary;
    }

    @Test
    @DisplayName("GET /api/freelancer/projects mengembalikan 200 untuk FREELANCER")
    @WithMockUser(username = "freelancer@jemari.com", roles = {"FREELANCER"})
    void getFreelancerProjects_asFreelancer_returnsOk() throws Exception {
        when(projectProgressService.getFreelancerProjects("freelancer@jemari.com"))
                .thenReturn(List.of(sampleProjectSummary()));

        mockMvc.perform(get("/api/freelancer/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].servicePackageTitle", is("Desain Logo")));
    }

    @Test
    @DisplayName("GET /api/freelancer/projects ditolak 403 untuk UMKM")
    @WithMockUser(username = "umkm@jemari.com", roles = {"UMKM"})
    void getFreelancerProjects_asUmkm_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/freelancer/projects"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/projects/{projectId}/progress dapat diakses oleh FREELANCER")
    @WithMockUser(username = "freelancer@jemari.com", roles = {"FREELANCER"})
    void getProgressNotes_asFreelancer_returnsOk() throws Exception {
        when(projectProgressService.getProgressNotes("freelancer@jemari.com", 1L))
                .thenReturn(List.of(sampleNote()));

        mockMvc.perform(get("/api/projects/{projectId}/progress", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data[0].title", is("Sketsa Awal")))
                .andExpect(jsonPath("$.data[0].progressPercentage", is(40)));
    }

    @Test
    @DisplayName("GET /api/projects/{projectId}/progress dapat diakses oleh UMKM")
    @WithMockUser(username = "umkm@jemari.com", roles = {"UMKM"})
    void getProgressNotes_asUmkm_returnsOk() throws Exception {
        when(projectProgressService.getProgressNotes("umkm@jemari.com", 1L))
                .thenReturn(List.of(sampleNote()));

        mockMvc.perform(get("/api/projects/{projectId}/progress", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data[0].title", is("Sketsa Awal")));
    }

    @Test
    @DisplayName("GET /api/projects/{projectId}/progress ditolak untuk ADMIN")
    @WithMockUser(username = "admin@jemari.com", roles = {"ADMIN"})
    void getProgressNotes_asAdmin_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/projects/{projectId}/progress", 1L))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/projects/{projectId}/progress mengembalikan 201 untuk FREELANCER")
    @WithMockUser(username = "freelancer@jemari.com", roles = {"FREELANCER"})
    void createProgressNote_asFreelancer_returnsCreated() throws Exception {
        CreateProgressNoteRequest request = new CreateProgressNoteRequest(
                "Sketsa Awal",
                "Membuat 3 pilihan sketsa logo.",
                40,
                "https://example.com/sketsa.png"
        );

        when(projectProgressService.createProgressNote(eq("freelancer@jemari.com"), eq(1L), any(CreateProgressNoteRequest.class)))
                .thenReturn(sampleNote());

        mockMvc.perform(post("/api/projects/{projectId}/progress", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", is(10)));
    }

    @Test
    @DisplayName("POST /api/projects/{projectId}/progress mengembalikan 400 jika input tidak valid")
    @WithMockUser(username = "freelancer@jemari.com", roles = {"FREELANCER"})
    void createProgressNote_invalidInput_returnsBadRequest() throws Exception {
        CreateProgressNoteRequest request = new CreateProgressNoteRequest("", "Deskripsi", 150, null);

        mockMvc.perform(post("/api/projects/{projectId}/progress", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Validasi input gagal")));
    }

    @Test
    @DisplayName("POST /api/projects/{projectId}/progress ditolak 403 untuk UMKM")
    @WithMockUser(username = "umkm@jemari.com", roles = {"UMKM"})
    void createProgressNote_asUmkm_returnsForbidden() throws Exception {
        CreateProgressNoteRequest request = new CreateProgressNoteRequest("Judul", "Deskripsi", 50, null);

        mockMvc.perform(post("/api/projects/{projectId}/progress", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/projects/{projectId}/progress/{noteId} mengembalikan 200 untuk FREELANCER")
    @WithMockUser(username = "freelancer@jemari.com", roles = {"FREELANCER"})
    void updateProgressNote_asFreelancer_returnsOk() throws Exception {
        UpdateProgressNoteRequest request = new UpdateProgressNoteRequest(
                "Finalisasi",
                "Siap dikirim",
                100,
                "https://example.com/final.zip"
        );

        ProgressNoteResponse updated = sampleNote();
        updated.setTitle("Finalisasi");
        updated.setProgressPercentage(100);

        when(projectProgressService.updateProgressNote(eq("freelancer@jemari.com"), eq(1L), eq(10L), any(UpdateProgressNoteRequest.class)))
                .thenReturn(updated);

        mockMvc.perform(put("/api/projects/{projectId}/progress/{noteId}", 1L, 10L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.progressPercentage", is(100)));
    }

    @Test
    @DisplayName("DELETE /api/projects/{projectId}/progress/{noteId} mengembalikan 200 untuk FREELANCER")
    @WithMockUser(username = "freelancer@jemari.com", roles = {"FREELANCER"})
    void deleteProgressNote_asFreelancer_returnsOk() throws Exception {
        doNothing().when(projectProgressService).deleteProgressNote("freelancer@jemari.com", 1L, 10L);

        mockMvc.perform(delete("/api/projects/{projectId}/progress/{noteId}", 1L, 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Catatan progres berhasil dihapus")));
    }

    @Test
    @DisplayName("DELETE /api/projects/{projectId}/progress/{noteId} ditolak 403 untuk UMKM")
    @WithMockUser(username = "umkm@jemari.com", roles = {"UMKM"})
    void deleteProgressNote_asUmkm_returnsForbidden() throws Exception {
        mockMvc.perform(delete("/api/projects/{projectId}/progress/{noteId}", 1L, 10L))
                .andExpect(status().isForbidden());
    }
}
