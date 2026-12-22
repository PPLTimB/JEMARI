package com.jemari.projectselection;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.projectselection.dto.SelectApplicantRequest;
import com.jemari.projectselection.dto.SelectApplicantResponse;
import com.jemari.projectselection.port.ApplicationSelectionPort;
import com.jemari.projectselection.port.ApplicationSnapshot;
import com.jemari.projectselection.port.ProjectCreationPort;
import com.jemari.projectselection.port.RequestSnapshot;
import com.jemari.projectselection.port.RequestStatusPort;
import com.jemari.projectselection.service.ProjectSelectionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Uji {@link ProjectSelectionService} tanpa Mockito.
 *
 * <p>Semua port disimulasikan dengan <b>fake in-memory sederhana</b> yang
 * langsung mengimplementasikan {@link ApplicationSelectionPort},
 * {@link RequestStatusPort}, dan {@link ProjectCreationPort}. Dengan pendekatan
 * manual ini, uji service tidak tergantung ByteBuddy/Mockito sehingga tidak
 * terkena error "Could not modify all classes"/"Could not initialize plugin:
 * interface org.mockito.plugins.MockMaker" pada Java versi baru (mis. JDK 27).
 *
 * <p>Counter/flag pada fake digunakan untuk memverifikasi apakah
 * {@code acceptAndRejectOthers}, {@code markInProgress}, dan
 * {@code createFromApplication} dipanggil atau tidak dipanggil.
 */
class ProjectSelectionServiceTest {

    private static final Long USER_ID = 10L;
    private static final Long APPLICATION_ID = 1L;
    private static final Long REQUEST_ID = 100L;
    private static final Long PROJECT_ID = 500L;

    private SelectApplicantRequest request(Long applicationId, String notes) {
        SelectApplicantRequest req = new SelectApplicantRequest();
        req.setApplicationId(applicationId);
        req.setNotes(notes);
        return req;
    }

    private ApplicationSnapshot application(String status) {
        ApplicationSnapshot app = new ApplicationSnapshot();
        app.setId(APPLICATION_ID);
        app.setRequestId(REQUEST_ID);
        app.setFreelancerId(20L);
        app.setStatus(status);
        return app;
    }

    private RequestSnapshot requestSnapshot(String status) {
        RequestSnapshot req = new RequestSnapshot();
        req.setId(REQUEST_ID);
        req.setOwnerUserId(USER_ID);
        req.setStatus(status);
        return req;
    }

    /* ------------------------------------------------------------------ *
     *  Fake in-memory port implementations                               *
     * ------------------------------------------------------------------ */

    private static class FakeApplicationSelectionPort implements ApplicationSelectionPort {

        ApplicationSnapshot application;
        boolean acceptAndRejectOthersCalled;
        Long lastRequestId;
        Long lastAcceptedApplicationId;
        RuntimeException exceptionToThrow;

        @Override
        public ApplicationSnapshot findById(Long applicationId) {
            return application;
        }

        @Override
        public void acceptAndRejectOthers(Long requestId, Long acceptedApplicationId) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            acceptAndRejectOthersCalled = true;
            this.lastRequestId = requestId;
            this.lastAcceptedApplicationId = acceptedApplicationId;
        }
    }

    private static class FakeRequestStatusPort implements RequestStatusPort {

        RequestSnapshot request;
        boolean markInProgressCalled;
        Long lastRequestId;

        @Override
        public RequestSnapshot findById(Long requestId) {
            return request;
        }

        @Override
        public void markInProgress(Long requestId) {
            markInProgressCalled = true;
            this.lastRequestId = requestId;
        }
    }

    private static class FakeProjectCreationPort implements ProjectCreationPort {

        Long projectIdToReturn = PROJECT_ID;
        boolean createFromApplicationCalled;
        Long lastApplicationId;
        String lastNotes;
        RuntimeException exceptionToThrow;

        @Override
        public Long createFromApplication(Long applicationId, String notes) {
            createFromApplicationCalled = true;
            this.lastApplicationId = applicationId;
            this.lastNotes = notes;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return projectIdToReturn;
        }
    }

    /* ------------------------------------------------------------------ *
     *  Test scenarios                                                    *
     * ------------------------------------------------------------------ */

    @Test
    @DisplayName("Happy path: request OPEN, lamaran PENDING, pemilik valid -> SelectApplicantResponse dengan status MENUNGGU_PEMBAYARAN / ACCEPTED / IN_PROGRESS")
    void selectApplicant_HappyPath_ReturnsExpectedResponse() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("PENDING");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("OPEN");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();

        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        SelectApplicantResponse response = service.selectApplicant(USER_ID, request(APPLICATION_ID, "catatan"));

        assertNotNull(response);
        assertEquals(PROJECT_ID, response.getProjectId());
        assertEquals(APPLICATION_ID, response.getApplicationId());
        assertEquals(REQUEST_ID, response.getRequestId());
        assertEquals("MENUNGGU_PEMBAYARAN", response.getProjectStatus());
        assertEquals("ACCEPTED", response.getApplicationStatus());
        assertEquals("IN_PROGRESS", response.getRequestStatus());

        // verifikasi port mutasi dipanggil dengan argumen yang benar
        assertEquals(true, appPort.acceptAndRejectOthersCalled, "acceptAndRejectOthers harus dipanggil");
        assertEquals(REQUEST_ID, appPort.lastRequestId);
        assertEquals(APPLICATION_ID, appPort.lastAcceptedApplicationId);
        assertEquals(true, reqPort.markInProgressCalled, "markInProgress harus dipanggil");
        assertEquals(REQUEST_ID, reqPort.lastRequestId);
        assertEquals(true, projPort.createFromApplicationCalled, "createFromApplication harus dipanggil");
        assertEquals(APPLICATION_ID, projPort.lastApplicationId);
        assertEquals("catatan", projPort.lastNotes);
    }

    @Test
    @DisplayName("Lamaran tidak ditemukan -> ResourceNotFoundException (404)")
    void selectApplicant_ApplicationNotFound_ThrowsResourceNotFoundException() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = null;
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> service.selectApplicant(USER_ID, request(APPLICATION_ID, null)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());

        // tidak ada port mutasi yang boleh dipanggil
        assertEquals(false, appPort.acceptAndRejectOthersCalled);
        assertEquals(false, reqPort.markInProgressCalled);
        assertEquals(false, projPort.createFromApplicationCalled);
    }

    @Test
    @DisplayName("Request tidak ditemukan -> ResourceNotFoundException (404)")
    void selectApplicant_RequestNotFound_ThrowsResourceNotFoundException() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("PENDING");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = null;
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> service.selectApplicant(USER_ID, request(APPLICATION_ID, null)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());

        assertEquals(false, appPort.acceptAndRejectOthersCalled);
        assertEquals(false, reqPort.markInProgressCalled);
        assertEquals(false, projPort.createFromApplicationCalled);
    }

    @Test
    @DisplayName("Bukan pemilik request -> AccessDeniedException (403) dan tidak memanggil port mutasi")
    void selectApplicant_NotOwner_ThrowsAccessDeniedException() {
        Long differentUserId = 99L;
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("PENDING");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("OPEN"); // ownerUserId = USER_ID (10), bukan 99
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> service.selectApplicant(differentUserId, request(APPLICATION_ID, null)));
        assertEquals("Anda bukan pemilik request ini", ex.getMessage());

        assertEquals(false, appPort.acceptAndRejectOthersCalled);
        assertEquals(false, reqPort.markInProgressCalled);
        assertEquals(false, projPort.createFromApplicationCalled);
    }

    @Test
    @DisplayName("Status request bukan OPEN (IN_PROGRESS) -> AppException 400")
    void selectApplicant_RequestNotOpen_ThrowsAppException() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("PENDING");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("IN_PROGRESS");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        AppException ex = assertThrows(AppException.class,
                () -> service.selectApplicant(USER_ID, request(APPLICATION_ID, null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());

        assertEquals(false, appPort.acceptAndRejectOthersCalled);
        assertEquals(false, reqPort.markInProgressCalled);
        assertEquals(false, projPort.createFromApplicationCalled);
    }

    @Test
    @DisplayName("Status request bukan OPEN (CLOSED) -> AppException 400")
    void selectApplicant_RequestClosed_ThrowsAppException() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("PENDING");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("CLOSED");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        AppException ex = assertThrows(AppException.class,
                () -> service.selectApplicant(USER_ID, request(APPLICATION_ID, null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());

        assertEquals(false, appPort.acceptAndRejectOthersCalled);
        assertEquals(false, reqPort.markInProgressCalled);
        assertEquals(false, projPort.createFromApplicationCalled);
    }

    @Test
    @DisplayName("Status lamaran WITHDRAWN -> AppException 400")
    void selectApplicant_ApplicationWithdrawn_ThrowsAppException400() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("WITHDRAWN");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("OPEN");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        AppException ex = assertThrows(AppException.class,
                () -> service.selectApplicant(USER_ID, request(APPLICATION_ID, null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());

        assertEquals(false, appPort.acceptAndRejectOthersCalled);
        assertEquals(false, reqPort.markInProgressCalled);
        assertEquals(false, projPort.createFromApplicationCalled);
    }

    @Test
    @DisplayName("Status lamaran REJECTED -> AppException 400")
    void selectApplicant_ApplicationRejected_ThrowsAppException400() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("REJECTED");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("OPEN");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        AppException ex = assertThrows(AppException.class,
                () -> service.selectApplicant(USER_ID, request(APPLICATION_ID, null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());

        assertEquals(false, appPort.acceptAndRejectOthersCalled);
        assertEquals(false, reqPort.markInProgressCalled);
        assertEquals(false, projPort.createFromApplicationCalled);
    }

    @Test
    @DisplayName("Status lamaran sudah ACCEPTED -> AppException 409")
    void selectApplicant_ApplicationAlreadyAccepted_ThrowsAppException409() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("ACCEPTED");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("OPEN");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        AppException ex = assertThrows(AppException.class,
                () -> service.selectApplicant(USER_ID, request(APPLICATION_ID, null)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());

        assertEquals(false, appPort.acceptAndRejectOthersCalled);
        assertEquals(false, reqPort.markInProgressCalled);
        assertEquals(false, projPort.createFromApplicationCalled);
    }

    @Test
    @DisplayName("projectCreationPort.createFromApplication melempar exception -> exception diteruskan (rollback transaksi)")
    void selectApplicant_ProjectCreationThrows_ExceptionPropagates() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("PENDING");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("OPEN");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        projPort.exceptionToThrow = new RuntimeException("DB down");
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.selectApplicant(USER_ID, request(APPLICATION_ID, "catatan")));
        assertEquals("DB down", ex.getMessage());

        // port mutasi sebelumnya tetap dipanggil sebelum project creation gagal
        assertEquals(true, appPort.acceptAndRejectOthersCalled);
        assertEquals(REQUEST_ID, appPort.lastRequestId);
        assertEquals(APPLICATION_ID, appPort.lastAcceptedApplicationId);
        assertEquals(true, reqPort.markInProgressCalled);
        assertEquals(REQUEST_ID, reqPort.lastRequestId);
        assertEquals(true, projPort.createFromApplicationCalled);
        assertEquals("catatan", projPort.lastNotes);
    }

    @Test
    @DisplayName("Catatan null tetap diperbolehkan (opsional)")
    void selectApplicant_NotesNull_StillWorks() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("PENDING");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("OPEN");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);

        assertDoesNotThrow(() -> service.selectApplicant(USER_ID, request(APPLICATION_ID, null)));
    }
}