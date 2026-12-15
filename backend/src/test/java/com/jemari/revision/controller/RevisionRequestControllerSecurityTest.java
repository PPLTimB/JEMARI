package com.jemari.revision.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.GlobalExceptionHandler;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.common.security.JwtAuthenticationFilter;
import com.jemari.common.security.JwtTokenProvider;
import com.jemari.common.security.SecurityConfig;
import com.jemari.revision.dto.CreateRevisionRequest;
import com.jemari.revision.dto.RevisionRequestResponse;
import com.jemari.revision.dto.RevisionStatusResponse;
import com.jemari.revision.dto.UpdateRevisionRequest;
import com.jemari.revision.entity.RevisionRequestStatus;
import com.jemari.revision.service.RevisionRequestService;
import com.jemari.user.CustomUserDetailsService;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RevisionRequestController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class RevisionRequestControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RevisionRequestService revisionRequestService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private final Long orderId = 100L;
    private final Long revisionId = 500L;
    private final Long umkmUserId = 10L;

    private UserPrincipal umkmPrincipal;
    private UserPrincipal freelancerPrincipal;
    private UserPrincipal adminPrincipal;

    @BeforeEach
    void setUp() {
        umkmPrincipal = buildPrincipal(umkmUserId, "umkm@jemari.com", Role.UMKM);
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

    @Nested
    @DisplayName("Pengujian Autorisasi Melalui Aturan SecurityConfig Asli + @PreAuthorize Controller")
    class AuthorizationTests {

        @Test
        @DisplayName("Role UMKM dapat mengakses GET /api/umkm/pesanan/{pesananId}/revisi/status")
        void getRevisionStatus_AsUmkm_ReturnsOk() throws Exception {
            RevisionStatusResponse statusResponse = new RevisionStatusResponse(
                    orderId, true, 2, "MENUNGGU_PERSETUJUAN", null
            );
            when(revisionRequestService.getRevisionStatus(orderId, umkmUserId)).thenReturn(statusResponse);

            mockMvc.perform(get("/api/umkm/pesanan/{pesananId}/revisi/status", orderId)
                            .with(user(umkmPrincipal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data.orderId", is(100)))
                    .andExpect(jsonPath("$.data.canRequest", is(true)))
                    .andExpect(jsonPath("$.data.remainingQuota", is(2)));
        }

        @Test
        @DisplayName("Role FREELANCER ditolak (403 Forbidden) pada endpoint revisi UMKM")
        void getRevisionStatus_AsFreelancer_ReturnsForbidden() throws Exception {
            mockMvc.perform(get("/api/umkm/pesanan/{pesananId}/revisi/status", orderId)
                            .with(user(freelancerPrincipal)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Role ADMIN ditolak (403 Forbidden) pada endpoint revisi UMKM")
        void getRevisionStatus_AsAdmin_ReturnsForbidden() throws Exception {
            mockMvc.perform(get("/api/umkm/pesanan/{pesananId}/revisi/status", orderId)
                            .with(user(adminPrincipal)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Tanpa token ditolak oleh aturan umum /api/umkm/** yang sudah ada")
        void getRevisionStatus_Unauthenticated_ReturnsForbidden() throws Exception {
            mockMvc.perform(get("/api/umkm/pesanan/{pesananId}/revisi/status", orderId))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Role FREELANCER dan ADMIN ditolak (403) pada POST, GET detail, PUT, dan DELETE revisi")
        void mutatingAndDetailEndpoints_NonUmkmRoles_ReturnForbidden() throws Exception {
            CreateRevisionRequest createReq = new CreateRevisionRequest("Perbaiki detail desain");
            UpdateRevisionRequest updateReq = new UpdateRevisionRequest("Ubah catatan");

            mockMvc.perform(post("/api/umkm/pesanan/{pesananId}/revisi", orderId)
                            .with(user(freelancerPrincipal))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createReq)))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/umkm/revisi/{id}", revisionId)
                            .with(user(adminPrincipal)))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/umkm/revisi/{id}", revisionId)
                            .with(user(freelancerPrincipal))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateReq)))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/umkm/revisi/{id}", revisionId)
                            .with(user(adminPrincipal)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Tanpa token ditolak pada POST, GET daftar, GET detail, PUT, dan DELETE revisi")
        void allEndpoints_Unauthenticated_ReturnForbidden() throws Exception {
            mockMvc.perform(post("/api/umkm/pesanan/{pesananId}/revisi", orderId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new CreateRevisionRequest("Catatan"))))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/umkm/pesanan/{pesananId}/revisi", orderId))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/umkm/revisi/{id}", revisionId))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/umkm/revisi/{id}", revisionId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new UpdateRevisionRequest("Catatan"))))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/umkm/revisi/{id}", revisionId))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("Pengujian Pemeriksaan Role Internal Controller (Independen dari SecurityConfig)")
    class ControllerInternalGuardTests {

        @Test
        @DisplayName("Controller langsung menolak FREELANCER dan ADMIN dengan 403 Forbidden")
        void directControllerCall_NonUmkmRoles_ThrowsForbidden() {
            RevisionRequestController controller = new RevisionRequestController(revisionRequestService);

            AppException freelancerEx = assertThrows(AppException.class,
                    () -> controller.getRevisionStatus(orderId, freelancerPrincipal));
            assertEquals(HttpStatus.FORBIDDEN, freelancerEx.getStatus());

            AppException adminEx = assertThrows(AppException.class,
                    () -> controller.createRevision(orderId, new CreateRevisionRequest("Catatan"), adminPrincipal));
            assertEquals(HttpStatus.FORBIDDEN, adminEx.getStatus());

            AppException unauthEx = assertThrows(AppException.class,
                    () -> controller.getRevisionById(revisionId, null));
            assertEquals(HttpStatus.UNAUTHORIZED, unauthEx.getStatus());

            verifyNoInteractions(revisionRequestService);
        }
    }

    @Nested
    @DisplayName("Pengujian CRUD Endpoint, Kepemilikan Pesanan, dan Validasi Input (Role UMKM)")
    class CrudAndValidationTests {

        @Test
        @DisplayName("POST /api/umkm/pesanan/{pesananId}/revisi valid mengembalikan 201 Created")
        void createRevision_Valid_ReturnsCreated() throws Exception {
            CreateRevisionRequest request = new CreateRevisionRequest("Tolong ubah font menjadi lebih tegas");
            RevisionRequestResponse response = new RevisionRequestResponse(
                    revisionId, orderId, umkmUserId, "Tolong ubah font menjadi lebih tegas",
                    RevisionRequestStatus.SUBMITTED, LocalDateTime.now(), LocalDateTime.now(), null
            );

            when(revisionRequestService.createRevision(eq(orderId), eq(umkmUserId), any(CreateRevisionRequest.class)))
                    .thenReturn(response);

            mockMvc.perform(post("/api/umkm/pesanan/{pesananId}/revisi", orderId)
                            .with(user(umkmPrincipal))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data.id", is(500)))
                    .andExpect(jsonPath("$.data.status", is("SUBMITTED")));
        }

        @Test
        @DisplayName("POST revisi dengan catatan kosong mengembalikan 400 Bad Request dengan field notes")
        void createRevision_BlankNotes_ReturnsBadRequest() throws Exception {
            CreateRevisionRequest request = new CreateRevisionRequest("   ");

            mockMvc.perform(post("/api/umkm/pesanan/{pesananId}/revisi", orderId)
                            .with(user(umkmPrincipal))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.message", is("Validasi input gagal")))
                    .andExpect(jsonPath("$.errors[0].field", is("notes")));
        }

        @Test
        @DisplayName("GET status mengembalikan 404 jika pesanan tidak ditemukan dan 403 jika bukan milik UMKM")
        void getRevisionStatus_OrderNotFoundOrNotOwned_Returns404Or403() throws Exception {
            when(revisionRequestService.getRevisionStatus(999L, umkmUserId))
                    .thenThrow(new ResourceNotFoundException("Pesanan dengan ID 999 tidak ditemukan"));
            when(revisionRequestService.getRevisionStatus(101L, umkmUserId))
                    .thenThrow(new AppException("Anda tidak memiliki akses terhadap pesanan ini", HttpStatus.FORBIDDEN));

            mockMvc.perform(get("/api/umkm/pesanan/{pesananId}/revisi/status", 999L)
                            .with(user(umkmPrincipal)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success", is(false)));

            mockMvc.perform(get("/api/umkm/pesanan/{pesananId}/revisi/status", 101L)
                            .with(user(umkmPrincipal)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success", is(false)));
        }

        @Test
        @DisplayName("GET /api/umkm/pesanan/{pesananId}/revisi mengembalikan daftar permintaan revisi")
        void getRevisionsByOrder_ReturnsOk() throws Exception {
            RevisionRequestResponse item = new RevisionRequestResponse(
                    revisionId, orderId, umkmUserId, "Perbaiki warna",
                    RevisionRequestStatus.SUBMITTED, LocalDateTime.now(), LocalDateTime.now(), null
            );
            when(revisionRequestService.getRevisionsByOrder(orderId, umkmUserId)).thenReturn(List.of(item));

            mockMvc.perform(get("/api/umkm/pesanan/{pesananId}/revisi", orderId)
                            .with(user(umkmPrincipal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data", hasSize(1)))
                    .andExpect(jsonPath("$.data[0].notes", is("Perbaiki warna")));
        }

        @Test
        @DisplayName("GET /api/umkm/revisi/{id} mengembalikan detail satu permintaan revisi")
        void getRevisionById_ReturnsOk() throws Exception {
            RevisionRequestResponse item = new RevisionRequestResponse(
                    revisionId, orderId, umkmUserId, "Perbaiki warna",
                    RevisionRequestStatus.SUBMITTED, LocalDateTime.now(), LocalDateTime.now(), null
            );
            when(revisionRequestService.getRevisionById(revisionId, umkmUserId)).thenReturn(item);

            mockMvc.perform(get("/api/umkm/revisi/{id}", revisionId)
                            .with(user(umkmPrincipal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data.id", is(500)));
        }

        @Test
        @DisplayName("PUT /api/umkm/revisi/{id} valid mengembalikan 200 OK")
        void updateRevision_Valid_ReturnsOk() throws Exception {
            UpdateRevisionRequest request = new UpdateRevisionRequest("Catatan revisi diperbarui");
            RevisionRequestResponse response = new RevisionRequestResponse(
                    revisionId, orderId, umkmUserId, "Catatan revisi diperbarui",
                    RevisionRequestStatus.SUBMITTED, LocalDateTime.now(), LocalDateTime.now(), null
            );
            when(revisionRequestService.updateRevision(eq(revisionId), eq(umkmUserId), any(UpdateRevisionRequest.class)))
                    .thenReturn(response);

            mockMvc.perform(put("/api/umkm/revisi/{id}", revisionId)
                            .with(user(umkmPrincipal))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data.notes", is("Catatan revisi diperbarui")));
        }

        @Test
        @DisplayName("PUT /api/umkm/revisi/{id} dengan catatan > 1000 karakter mengembalikan 400 Bad Request")
        void updateRevision_TooLongNotes_ReturnsBadRequest() throws Exception {
            UpdateRevisionRequest request = new UpdateRevisionRequest("x".repeat(1001));

            mockMvc.perform(put("/api/umkm/revisi/{id}", revisionId)
                            .with(user(umkmPrincipal))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.errors[0].field", is("notes")));
        }

        @Test
        @DisplayName("DELETE /api/umkm/revisi/{id} berhasil menarik permintaan revisi")
        void withdrawRevision_ReturnsOk() throws Exception {
            RevisionRequestResponse response = new RevisionRequestResponse(
                    revisionId, orderId, umkmUserId, "Catatan revisi",
                    RevisionRequestStatus.WITHDRAWN, LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now()
            );
            when(revisionRequestService.withdrawRevision(revisionId, umkmUserId)).thenReturn(response);

            mockMvc.perform(delete("/api/umkm/revisi/{id}", revisionId)
                            .with(user(umkmPrincipal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data.status", is("WITHDRAWN")));
        }
    }
}
