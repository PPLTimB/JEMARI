package com.jemari.adminmonitoring;

import com.jemari.adminmonitoring.dto.AdminMonitoringItemResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringPageResponse;
import com.jemari.adminmonitoring.dto.AdminMonitoringSummaryResponse;
import com.jemari.adminmonitoring.port.AdminMonitoringDataPort;
import com.jemari.adminmonitoring.service.AdminMonitoringService;
import com.jemari.common.exception.AppException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Uji {@link AdminMonitoringService} tanpa Mockito.
 *
 * <p>Semua port disimulasikan dengan <b>fake manual</b> yang langsung
 * mengimplementasikan {@link AdminMonitoringDataPort}. Pendekatan manual ini
 * agar uji service tidak tergantung ByteBuddy/Mockito sehingga aman di JDK 27.
 */
class AdminMonitoringServiceTest {

    /* ------------------------------------------------------------------ *
     *  Fake in-memory port                                               *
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

        boolean getSummaryCalled;
        boolean getRequestsCalled;
        boolean getRequestByIdCalled;
        boolean getProjectsCalled;
        boolean getProjectByIdCalled;
        boolean getEscrowsCalled;
        boolean getEscrowByIdCalled;

        String lastRequestsStatus;
        String lastRequestsKeyword;
        int lastRequestsPage;
        int lastRequestsSize;

        String lastProjectsStatus;
        String lastProjectsKeyword;
        int lastProjectsPage;
        int lastProjectsSize;

        String lastEscrowsStatus;
        int lastEscrowsPage;
        int lastEscrowsSize;

        @Override
        public AdminMonitoringSummaryResponse getSummary() {
            getSummaryCalled = true;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return summary;
        }

        @Override
        public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getRequests(String status,
                                                                                    String keyword,
                                                                                    int page, int size) {
            getRequestsCalled = true;
            lastRequestsStatus = status;
            lastRequestsKeyword = keyword;
            lastRequestsPage = page;
            lastRequestsSize = size;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return requestsPage;
        }

        @Override
        public AdminMonitoringItemResponse getRequestById(Long id) {
            getRequestByIdCalled = true;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return requestById;
        }

        @Override
        public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getProjects(String status,
                                                                                    String keyword,
                                                                                    int page, int size) {
            getProjectsCalled = true;
            lastProjectsStatus = status;
            lastProjectsKeyword = keyword;
            lastProjectsPage = page;
            lastProjectsSize = size;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return projectsPage;
        }

        @Override
        public AdminMonitoringItemResponse getProjectById(Long id) {
            getProjectByIdCalled = true;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return projectById;
        }

        @Override
        public AdminMonitoringPageResponse<AdminMonitoringItemResponse> getEscrows(String status,
                                                                                   int page, int size) {
            getEscrowsCalled = true;
            lastEscrowsStatus = status;
            lastEscrowsPage = page;
            lastEscrowsSize = size;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return escrowsPage;
        }

        @Override
        public AdminMonitoringItemResponse getEscrowById(Long id) {
            getEscrowByIdCalled = true;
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

    private AdminMonitoringService service(FakeAdminMonitoringDataPort port) {
        return new AdminMonitoringService(port);
    }

    /* ------------------------------------------------------------------ *
     *  Test: getSummary                                                  *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("getSummary happy path -> mengembalikan summary dari port")
    void getSummary_HappyPath_ReturnsSummary() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.summary = summary();

        AdminMonitoringService svc = service(port);
        AdminMonitoringSummaryResponse result = svc.getSummary();

        assertNotNull(result);
        assertEquals(10, result.getTotalRequests());
        assertEquals(20, result.getTotalProjects());
        assertEquals(15, result.getTotalEscrows());
        assertEquals(3, result.getOpenRequests());
        assertEquals(7, result.getActiveProjects());
        assertEquals(5, result.getHeldEscrows());
        assertEquals(10, result.getReleasedEscrows());
        assertEquals(true, port.getSummaryCalled);
    }

    @Test
    @DisplayName("getSummary port melempar AppException 503 -> exception diteruskan")
    void getSummary_PortThrows503_ExceptionPropagates() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.exceptionToThrow = new AppException("belum diimplementasi", HttpStatus.SERVICE_UNAVAILABLE);

        AdminMonitoringService svc = service(port);
        AppException ex = assertThrows(AppException.class, svc::getSummary);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
    }

    /* ------------------------------------------------------------------ *
     *  Test: getRequests                                                 *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("getRequests happy path -> mengembalikan page request dari port")
    void getRequests_HappyPath_ReturnsPage() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.requestsPage = pageOf(item(1L, "REQUEST", "Judul Request", "OPEN"));

        AdminMonitoringService svc = service(port);
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> result =
                svc.getRequests("OPEN", "kue", 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals("REQUEST", result.getItems().get(0).getType());
        assertEquals(true, port.getRequestsCalled);
        assertEquals("OPEN", port.lastRequestsStatus);
        assertEquals("kue", port.lastRequestsKeyword);
        assertEquals(0, port.lastRequestsPage);
        assertEquals(10, port.lastRequestsSize);
    }

    @Test
    @DisplayName("getRequests page < 0 -> AppException 400")
    void getRequests_PageNegative_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class,
                () -> svc.getRequests(null, null, -1, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getRequestsCalled);
    }

    @Test
    @DisplayName("getRequests size < 1 -> AppException 400")
    void getRequests_SizeZero_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class,
                () -> svc.getRequests(null, null, 0, 0));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getRequestsCalled);
    }

    @Test
    @DisplayName("getRequests size > 100 -> AppException 400")
    void getRequests_SizeOver100_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class,
                () -> svc.getRequests(null, null, 0, 101));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getRequestsCalled);
    }

    @Test
    @DisplayName("getRequests port melempar AppException 404 -> exception diteruskan")
    void getRequests_PortThrows404_ExceptionPropagates() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.exceptionToThrow = new AppException("tidak ditemukan", HttpStatus.NOT_FOUND);
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class,
                () -> svc.getRequests(null, null, 0, 10));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    @DisplayName("getRequests null page/size -> default page=0 size=10 dipakai")
    void getRequests_NullPageSize_DefaultsApplied() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.requestsPage = pageOf();
        AdminMonitoringService svc = service(port);

        svc.getRequests(null, null, null, null);

        assertEquals(true, port.getRequestsCalled);
        assertEquals(0, port.lastRequestsPage);
        assertEquals(10, port.lastRequestsSize);
    }
    /* ------------------------------------------------------------------ *
     *  Test: getRequestById                                              *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("getRequestById happy path -> mengembalikan item request dari port")
    void getRequestById_HappyPath_ReturnsItem() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.requestById = item(100L, "REQUEST", "Judul Request", "OPEN");

        AdminMonitoringService svc = service(port);
        AdminMonitoringItemResponse result = svc.getRequestById(100L);

        assertNotNull(result);
        assertEquals(100L, result.getId());
        assertEquals("REQUEST", result.getType());
        assertEquals(true, port.getRequestByIdCalled);
    }

    @Test
    @DisplayName("getRequestById id null -> AppException 400")
    void getRequestById_NullId_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class, () -> svc.getRequestById(null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getRequestByIdCalled);
    }

    @Test
    @DisplayName("getRequestById port melempar AppException 503 -> exception diteruskan")
    void getRequestById_PortThrows503_ExceptionPropagates() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.exceptionToThrow = new AppException("belum diimplementasi", HttpStatus.SERVICE_UNAVAILABLE);
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class, () -> svc.getRequestById(1L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
    }

    /* ------------------------------------------------------------------ *
     *  Test: getProjects                                                 *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("getProjects happy path -> mengembalikan page project dari port")
    void getProjects_HappyPath_ReturnsPage() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.projectsPage = pageOf(item(200L, "PROJECT", "Judul Project", "BERJALAN"));

        AdminMonitoringService svc = service(port);
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> result =
                svc.getProjects("BERJALAN", "paket", 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals("PROJECT", result.getItems().get(0).getType());
        assertEquals(true, port.getProjectsCalled);
        assertEquals("BERJALAN", port.lastProjectsStatus);
        assertEquals("paket", port.lastProjectsKeyword);
        assertEquals(0, port.lastProjectsPage);
        assertEquals(10, port.lastProjectsSize);
    }

    @Test
    @DisplayName("getProjects page < 0 -> AppException 400")
    void getProjects_PageNegative_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class,
                () -> svc.getProjects(null, null, -1, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getProjectsCalled);
    }

    @Test
    @DisplayName("getProjects size > 100 -> AppException 400")
    void getProjects_SizeOver100_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class,
                () -> svc.getProjects(null, null, 0, 200));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getProjectsCalled);
    }

    /* ------------------------------------------------------------------ *
     *  Test: getProjectById                                              *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("getProjectById happy path -> mengembalikan item project dari port")
    void getProjectById_HappyPath_ReturnsItem() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.projectById = item(300L, "PROJECT", "Judul Project", "SELESAI");

        AdminMonitoringService svc = service(port);
        AdminMonitoringItemResponse result = svc.getProjectById(300L);

        assertNotNull(result);
        assertEquals(300L, result.getId());
        assertEquals("PROJECT", result.getType());
        assertEquals(true, port.getProjectByIdCalled);
    }

    @Test
    @DisplayName("getProjectById id null -> AppException 400")
    void getProjectById_NullId_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class, () -> svc.getProjectById(null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getProjectByIdCalled);
    }

    /* ------------------------------------------------------------------ *
     *  Test: getEscrows                                                  *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("getEscrows happy path -> mengembalikan page escrow dari port")
    void getEscrows_HappyPath_ReturnsPage() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.escrowsPage = pageOf(item(400L, "ESCROW", "Escrow #400", "DITAHAN"));

        AdminMonitoringService svc = service(port);
        AdminMonitoringPageResponse<AdminMonitoringItemResponse> result =
                svc.getEscrows("DITAHAN", 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals("ESCROW", result.getItems().get(0).getType());
        assertEquals(true, port.getEscrowsCalled);
        assertEquals("DITAHAN", port.lastEscrowsStatus);
        assertEquals(0, port.lastEscrowsPage);
        assertEquals(10, port.lastEscrowsSize);
    }

    @Test
    @DisplayName("getEscrows page < 0 -> AppException 400")
    void getEscrows_PageNegative_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class,
                () -> svc.getEscrows(null, -1, 10));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getEscrowsCalled);
    }

    @Test
    @DisplayName("getEscrows size < 1 -> AppException 400")
    void getEscrows_SizeZero_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class,
                () -> svc.getEscrows(null, 0, 0));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getEscrowsCalled);
    }

    /* ------------------------------------------------------------------ *
     *  Test: getEscrowById                                               *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("getEscrowById happy path -> mengembalikan item escrow dari port")
    void getEscrowById_HappyPath_ReturnsItem() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.escrowById = item(500L, "ESCROW", "Escrow #500", "DILEPAS");

        AdminMonitoringService svc = service(port);
        AdminMonitoringItemResponse result = svc.getEscrowById(500L);

        assertNotNull(result);
        assertEquals(500L, result.getId());
        assertEquals("ESCROW", result.getType());
        assertEquals(true, port.getEscrowByIdCalled);
    }

    @Test
    @DisplayName("getEscrowById id null -> AppException 400")
    void getEscrowById_NullId_Throws400() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class, () -> svc.getEscrowById(null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(false, port.getEscrowByIdCalled);
    }

    @Test
    @DisplayName("getEscrowById port melempar AppException 404 -> exception diteruskan")
    void getEscrowById_PortThrows404_ExceptionPropagates() {
        FakeAdminMonitoringDataPort port = new FakeAdminMonitoringDataPort();
        port.exceptionToThrow = new AppException("tidak ditemukan", HttpStatus.NOT_FOUND);
        AdminMonitoringService svc = service(port);

        AppException ex = assertThrows(AppException.class, () -> svc.getEscrowById(1L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }
}



