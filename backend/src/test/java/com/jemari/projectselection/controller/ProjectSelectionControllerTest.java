package com.jemari.projectselection.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.projectselection.dto.SelectApplicantRequest;
import com.jemari.projectselection.dto.SelectApplicantResponse;
import com.jemari.projectselection.port.ApplicationSelectionPort;
import com.jemari.projectselection.port.ApplicationSnapshot;
import com.jemari.projectselection.port.ProjectCreationPort;
import com.jemari.projectselection.port.RequestSnapshot;
import com.jemari.projectselection.port.RequestStatusPort;
import com.jemari.projectselection.service.ProjectSelectionService;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserPrincipal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain JUnit 5 unit test (tanpa @WebMvcTest / Spring TestContext / Mockito)
 * agar aman di JDK 27. Pengujian @PreAuthorize("hasRole('UMKM')") -> 403
 * (FREELANCER & tanpa token) diverifikasi manual atau di environment JDK 21.
 */
class ProjectSelectionControllerTest {

    private static final Long UMKM_USER_ID = 10L;
    private static final Long APPLICATION_ID = 1L;
    private static final Long REQUEST_ID = 100L;
    private static final Long PROJECT_ID = 500L;

    private static class FakeApplicationSelectionPort implements ApplicationSelectionPort {
        ApplicationSnapshot application;
        boolean acceptAndRejectOthersCalled;
        Long lastRequestId;
        Long lastAcceptedApplicationId;
        RuntimeException exceptionToThrow;

        @Override
        public ApplicationSnapshot findById(Long applicationId) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return application;
        }

        @Override
        public void acceptAndRejectOthers(Long requestId, Long acceptedApplicationId) {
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

    private UserPrincipal umkmPrincipal() {
        User user = new User();
        user.setId(UMKM_USER_ID);
        user.setEmail("umkm@jemari.com");
        user.setPasswordHash("encoded");
        user.setRole(Role.UMKM);
        user.setActive(true);
        return new UserPrincipal(user);
    }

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
        req.setOwnerUserId(UMKM_USER_ID);
        req.setStatus(status);
        return req;
    }

    private ProjectSelectionController createController(
            ApplicationSelectionPort appPort,
            RequestStatusPort reqPort,
            ProjectCreationPort projPort) {
        ProjectSelectionService service = new ProjectSelectionService(appPort, reqPort, projPort);
        return new ProjectSelectionController(service);
    }

    @Test
    @DisplayName("Happy path UMKM memilih pelamar -> 201")
    void selectApplicant_success() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.application = application("PENDING");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        reqPort.request = requestSnapshot("OPEN");
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();

        ProjectSelectionController controller = createController(appPort, reqPort, projPort);
        ResponseEntity<ApiResponse<SelectApplicantResponse>> response =
                controller.selectApplicant(request(APPLICATION_ID, "Catatan"), umkmPrincipal());

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(PROJECT_ID, response.getBody().getData().getProjectId());
        assertTrue(appPort.acceptAndRejectOthersCalled);
        assertEquals(REQUEST_ID, appPort.lastRequestId);
        assertEquals(APPLICATION_ID, appPort.lastAcceptedApplicationId);
        assertTrue(reqPort.markInProgressCalled);
        assertEquals(REQUEST_ID, reqPort.lastRequestId);
        assertTrue(projPort.createFromApplicationCalled);
        assertEquals(APPLICATION_ID, projPort.lastApplicationId);
        assertEquals("Catatan", projPort.lastNotes);
    }

    @Test
    @DisplayName("Exception dari port diteruskan keluar")
    void selectApplicant_propagatesException() {
        FakeApplicationSelectionPort appPort = new FakeApplicationSelectionPort();
        appPort.exceptionToThrow = new RuntimeException("Boom");
        FakeRequestStatusPort reqPort = new FakeRequestStatusPort();
        FakeProjectCreationPort projPort = new FakeProjectCreationPort();

        ProjectSelectionController controller = createController(appPort, reqPort, projPort);

        assertThrows(RuntimeException.class,
                () -> controller.selectApplicant(request(APPLICATION_ID, "Catatan"), umkmPrincipal()));
    }
}