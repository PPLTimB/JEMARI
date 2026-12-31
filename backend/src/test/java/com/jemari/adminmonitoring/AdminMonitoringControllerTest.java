package com.jemari.adminmonitoring;

import com.jemari.adminmonitoring.controller.AdminMonitoringController;
import com.jemari.adminmonitoring.dto.AdminMonitoringItemResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringPageResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringSummaryResponse;
import com.jemari.adminmonitoring.port.AdminMonitoringDataPort;
import com.jemari.adminmonitoring.service.AdminMonitoringService;
import com.jemari.common.dto.ApiResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain JUnit 5 unit test (tanpa @WebMvcTest / Spring TestContext / Mockito)
 * untuk {@link AdminMonitoringController}.
 *
 * <p>Service disimulasikan dengan stub manual. Pengujian
 * {@code @PreAuthorize("hasRole('ADMIN')")} -> 403 diverifikasi manually atau
 * di environment JDK 21.
 */
class AdminMonitoringControllerTest {

    /* ------------------------------------------------------------------ *
     *  Fake in-memory data port                                          *
     * ------------------------------------------------------------------ */

    private static class FakeAdminMonitoringDataPort implements AdminMonitoringDataPort {

        AdminMonitoringSummaryResponse summary;
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> requestsPage;
        AdminMonitoringItemResponse requestById;
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> projectsPage;
        AdminMonitoringItemResponse projectById;
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> escrowsPage;
        AdminMonitoringItemResponse escrowById;

        RuntimeException exceptionToThrow;

        @Override
        public AdminMonitoringSummaryResponse getSummary() {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return summary;
        }

        @Override
        public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getRequests(String status,
                                                                                    String keyword,
                                                                                    int page, int size) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return requestsPage;
        }

        @Override
        public AdminMonitoringItemResponse getRequestById(Long id) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return requestById;
        }

        @Override
        public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getProjects(String status,
                                                                                    String keyword,
                                                                                    int page, int size) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return projectsPage;
        }

        @Override
        public AdminMonitoringItemResponse getProjectById(Long id) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return projectById;
        }

        @Override
        public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getEscrows(String status,
                                                                                   int page, int size) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return escrowsPage;
        }

        @Override
        public AdminMonitoringItemResponse getEscrowById(Long id) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return escrowById;
        }
    }

    /* ------------------------------------------------------------------ *
     *  Helper                                                            *
     * ------------------------------------------------------------------ */

    private AdminMonitoringSummaryResponse summary() {
        AdminMonitoringSummaryResponse s = new AdminMonitoringSummaryResponse();
        s.setTotalRequests(10);
        s.setTotalProjects(20);
        s.setTotalEscrows(15);
        s.setOpenRequests(3);
        s.setActiveProjects(7);
        s.setHeldEscrows(5);
        s.setReleasedEscrows(10);
        return s;
    }

    private AdminMonitoringItemResponse item(Long id, String type, String title, String status) {
        AdminMonitoringItemResponse it = new AdminMonitoringItemResponse();
        it.setId(id);
        it.setType(type);
        it.setTitle(title);
        it.setStatus(status);
        it.setOwnerName("UMKM Contoh");
        it.setAmount("1.000.000");
        it.setCreatedAt("2026-01-01T00:00:00");
        return it;
    }

    private AdminMonitoringPageResponse<AdminMonitoringItemResponse> pageOf(AdminMonitoringItemResponse... items) {
        List<AdminMonitoringItemResponse> list = (items.length == 0)
                ? Collections.emptyList()
                : List.of(items);
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> p = new AdminMonitoringPageResponse<>();
        p.setItems(list);
        p.setPage(0);
        p.setSize(10);
        p.setTotalElements(list.size());
        p.setTotalPages(1);
        return p;
    }

    private AdminMonitoringController controller(FakeAdminMonitoringDataPort port) {
        AdminMonitoringService service = new AdminMonitoringService(port);
        return new AdminMonitoringController(service);
    }

    /* ------------------------------------------------------------------ *
     *  Test: GET /summary                                                *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("GET /summary happy path -> 200 dengan data summary")
    void getSummary_Success() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.summary = summary();

        AdminMonitoringController ctrl = controller(svc);
        ResponseEntity<ApiResponse<AdminMonitoringSummaryResponse>> response = ctrl.getSummary();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(10, response.getBody().getData().getTotalRequests());
        assertEquals(20, response.getBody().getData().getTotalProjects());
        assertEquals(15, response.getBody().getData().getTotalEscrows());
    }

    @Test
    @DisplayName("GET /summary service melempar exception -> exception diteruskan")
    void getSummary_ServiceThrows_ExceptionPropagates() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.exceptionToThrow = new RuntimeException("Boom");

        AdminMonitoringController ctrl = controller(svc);
        assertThrows(RuntimeException.class, ctrl::getSummary);
    }

    /* ------------------------------------------------------------------ *
     *  Test: GET /requests                                               *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("GET /requests happy path -> 200 dengan data page request")
    void getRequests_Success() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.requestsPage = pageOf(item(1L, "REQUEST", "Judul Request", "OPEN"));

        AdminMonitoringController ctrl = controller(svc);
        ResponseEntity<ApiResponse<AdminMonitoringPageResponse<AdminMonitoringItemResponse>>> response =
                ctrl.getRequests("OPEN", "kue", 0, 10);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(1, response.getBody().getData().getItems().size());
        assertEquals("REQUEST", response.getBody().getData().getItems().get(0).getType());
    }

    @Test
    @DisplayName("GET /requests default page/size -> 200")
    void getRequests_DefaultPageSize_Success() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.requestsPage = pageOf();

        AdminMonitoringController ctrl = controller(svc);
        ResponseEntity<ApiResponse<AdminMonitoringPageResponse<AdminMonitoringItemResponse>>> response =
                ctrl.getRequests(null, null, null, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
    }

    @Test
    @DisplayName("GET /requests service melempar exception -> exception diteruskan")
    void getRequests_ServiceThrows_ExceptionPropagates() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.exceptionToThrow = new RuntimeException("Boom");

        AdminMonitoringController ctrl = controller(svc);
        assertThrows(RuntimeException.class,
                () -> ctrl.getRequests(null, null, 0, 10));
    }

    /* ------------------------------------------------------------------ *
     *  Test: GET /requests/{id}                                          *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("GET /requests/{id} happy path -> 200 dengan data item request")
    void getRequestById_Success() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.requestById = item(100L, "REQUEST", "Judul Request", "OPEN");

        AdminMonitoringController ctrl = controller(svc);
        ResponseEntity<ApiResponse<AdminMonitoringItemResponse>> response = ctrl.getRequestById(100L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(100L, response.getBody().getData().getId());
        assertEquals("REQUEST", response.getBody().getData().getType());
    }

    @Test
    @DisplayName("GET /requests/{id} service melempar exception -> exception diteruskan")
    void getRequestById_ServiceThrows_ExceptionPropagates() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.exceptionToThrow = new RuntimeException("Boom");

        AdminMonitoringController ctrl = controller(svc);
        assertThrows(RuntimeException.class, () -> ctrl.getRequestById(1L));
    }

    /* ------------------------------------------------------------------ *
     *  Test: GET /projects                                               *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("GET /projects happy path -> 200 dengan data page project")
    void getProjects_Success() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.projectsPage = pageOf(item(200L, "PROJECT", "Judul Project", "BERJALAN"));

        AdminMonitoringController ctrl = controller(svc);
        ResponseEntity<ApiResponse<AdminMonitoringPageResponse<AdminMonitoringItemResponse>>> response =
                ctrl.getProjects("BERJALAN", "paket", 0, 10);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(1, response.getBody().getData().getItems().size());
        assertEquals("PROJECT", response.getBody().getData().getItems().get(0).getType());
    }

    @Test
    @DisplayName("GET /projects service melempar exception -> exception diteruskan")
    void getProjects_ServiceThrows_ExceptionPropagates() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.exceptionToThrow = new RuntimeException("Boom");

        AdminMonitoringController ctrl = controller(svc);
        assertThrows(RuntimeException.class,
                () -> ctrl.getProjects(null, null, 0, 10));
    }

    /* ------------------------------------------------------------------ *
     *  Test: GET /escrows                                                *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("GET /escrows happy path -> 200 dengan data page escrow")
    void getEscrows_Success() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.escrowsPage = pageOf(item(400L, "ESCROW", "Escrow #400", "DITAHAN"));

        AdminMonitoringController ctrl = controller(svc);
        ResponseEntity<ApiResponse<AdminMonitoringPageResponse<AdminMonitoringItemResponse>>> response =
                ctrl.getEscrows("DITAHAN", 0, 10);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(1, response.getBody().getData().getItems().size());
        assertEquals("ESCROW", response.getBody().getData().getItems().get(0).getType());
    }

    @Test
    @DisplayName("GET /escrows service melempar exception -> exception diteruskan")
    void getEscrows_ServiceThrows_ExceptionPropagates() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.exceptionToThrow = new RuntimeException("Boom");

        AdminMonitoringController ctrl = controller(svc);
        assertThrows(RuntimeException.class,
                () -> ctrl.getEscrows(null, 0, 10));
    }

    /* ------------------------------------------------------------------ *
     *  Test: GET /escrows/{id}                                           *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("GET /escrows/{id} happy path -> 200 dengan data item escrow")
    void getEscrowById_Success() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.escrowById = item(500L, "ESCROW", "Escrow #500", "DILEPAS");

        AdminMonitoringController ctrl = controller(svc);
        ResponseEntity<ApiResponse<AdminMonitoringItemResponse>> response = ctrl.getEscrowById(500L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(500L, response.getBody().getData().getId());
        assertEquals("ESCROW", response.getBody().getData().getType());
    }

    @Test
    @DisplayName("GET /escrows/{id} service melempar exception -> exception diteruskan")
    void getEscrowById_ServiceThrows_ExceptionPropagates() {
        FakeAdminMonitoringDataPort svc = new FakeAdminMonitoringDataPort();
        svc.exceptionToThrow = new RuntimeException("Boom");

        AdminMonitoringController ctrl = controller(svc);
        assertThrows(RuntimeException.class, () -> ctrl.getEscrowById(1L));
    }
}
