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
    }
}