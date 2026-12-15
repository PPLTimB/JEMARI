package com.jemari.request;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileService;
import com.jemari.request.dto.SaveRequestDto;
import com.jemari.request.dto.SavedRequestResponse;
import com.jemari.request.dto.UpdateSavedRequestNoteDto;
import com.jemari.request.entity.SavedRequest;
import com.jemari.request.repository.SavedRequestRepository;
import com.jemari.request.service.DefaultSavedRequestService;
import com.jemari.umkm.BusinessScale;
import com.jemari.umkm.UmkmProfile;
import com.jemari.user.Role;
import com.jemari.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SavedRequestServiceTest {

    @Mock
    private SavedRequestRepository savedRequestRepository;

    @Mock
    private RequestService requestService;

    @Mock
    private FreelancerProfileService freelancerProfileService;

    @InjectMocks
    private DefaultSavedRequestService savedRequestService;

    private User freelancerUser;
    private FreelancerProfile freelancerProfile;
    private ServiceRequest openRequest;
    private SavedRequest savedRequest;

    @BeforeEach
    void setUp() {
        freelancerUser = new User();
        freelancerUser.setId(20L);
        freelancerUser.setEmail("freelancer@jemari.com");
        freelancerUser.setRole(Role.FREELANCER);
        freelancerUser.setActive(true);

        freelancerProfile = new FreelancerProfile(freelancerUser, "Budi Freelancer");
        freelancerProfile.setId(200L);

        UmkmProfile umkmProfile = new UmkmProfile();
        umkmProfile.setBusinessName("Toko Kue Ani");
        umkmProfile.setCategory("Kuliner");
        umkmProfile.setBusinessScale(BusinessScale.MIKRO);
        umkmProfile.setActive(true);

        openRequest = new ServiceRequest(
                umkmProfile,
                "Foto Produk Kue",
                "Fotografi",
                "Butuh foto 10 varian kue",
                new BigDecimal("350000"),
                LocalDate.now().plusDays(5)
        );
        openRequest.setId(100L);
        openRequest.setStatus(RequestStatus.OPEN);
        openRequest.setActive(true);

        savedRequest = new SavedRequest(freelancerProfile, openRequest, "Cocok untuk portofolio kuliner");
        savedRequest.setId(500L);
    }

    @Test
    void saveRequest_Success_WithNote() {
        SaveRequestDto dto = new SaveRequestDto(100L, "  Cocok untuk portofolio kuliner  ");

        when(freelancerProfileService.getOrCreateProfileEntity(20L)).thenReturn(freelancerProfile);
        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(savedRequestRepository.existsByFreelancerProfileIdAndRequestId(200L, 100L)).thenReturn(false);
        when(savedRequestRepository.save(any(SavedRequest.class))).thenAnswer(invocation -> {
            SavedRequest sr = invocation.getArgument(0);
            sr.setId(501L);
            return sr;
        });

        SavedRequestResponse response = savedRequestService.saveRequest(20L, dto);

        assertNotNull(response);
        assertEquals(501L, response.getId());
        assertEquals(100L, response.getRequestId());
        assertEquals("Cocok untuk portofolio kuliner", response.getNote());
        assertEquals("Toko Kue Ani", response.getUmkmBusinessName());
        assertTrue(response.isAvailable());
    }

    @Test
    void saveRequest_Success_BlankNoteNormalizedToNull() {
        SaveRequestDto dto = new SaveRequestDto(100L, "   ");

        when(freelancerProfileService.getOrCreateProfileEntity(20L)).thenReturn(freelancerProfile);
        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(savedRequestRepository.existsByFreelancerProfileIdAndRequestId(200L, 100L)).thenReturn(false);
        when(savedRequestRepository.save(any(SavedRequest.class))).thenAnswer(invocation -> {
            SavedRequest sr = invocation.getArgument(0);
            sr.setId(502L);
            return sr;
        });

        SavedRequestResponse response = savedRequestService.saveRequest(20L, dto);

        assertNull(response.getNote());
    }

    @Test
    void saveRequest_Fail_RequestNotOpen() {
        openRequest.setStatus(RequestStatus.CLOSED);
        SaveRequestDto dto = new SaveRequestDto(100L, "Catatan");

        when(freelancerProfileService.getOrCreateProfileEntity(20L)).thenReturn(freelancerProfile);
        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);

        AppException ex = assertThrows(AppException.class, () ->
                savedRequestService.saveRequest(20L, dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(savedRequestRepository, never()).save(any());
    }

    @Test
    void saveRequest_Fail_Duplicate() {
        SaveRequestDto dto = new SaveRequestDto(100L, "Catatan");

        when(freelancerProfileService.getOrCreateProfileEntity(20L)).thenReturn(freelancerProfile);
        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(savedRequestRepository.existsByFreelancerProfileIdAndRequestId(200L, 100L)).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () ->
                savedRequestService.saveRequest(20L, dto));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(savedRequestRepository, never()).save(any());
    }

    @Test
    void getMySavedRequests_Success() {
        when(freelancerProfileService.findProfileEntityByUserId(20L)).thenReturn(Optional.of(freelancerProfile));
        when(savedRequestRepository.findByFreelancerProfileIdAndRequestActiveTrueOrderByCreatedAtDesc(200L))
                .thenReturn(List.of(savedRequest));

        List<SavedRequestResponse> result = savedRequestService.getMySavedRequests(20L);

        assertEquals(1, result.size());
        assertEquals(500L, result.get(0).getId());
        assertEquals("Foto Produk Kue", result.get(0).getRequestTitle());
    }

    @Test
    void getMySavedRequests_EmptyWhenProfileMissing() {
        when(freelancerProfileService.findProfileEntityByUserId(20L)).thenReturn(Optional.empty());

        List<SavedRequestResponse> result = savedRequestService.getMySavedRequests(20L);

        assertTrue(result.isEmpty());
        verifyNoInteractions(savedRequestRepository);
    }

    @Test
    void updateNote_Success() {
        UpdateSavedRequestNoteDto dto = new UpdateSavedRequestNoteDto("  Tawarkan paket 350rb  ");

        when(savedRequestRepository.findById(500L)).thenReturn(Optional.of(savedRequest));
        when(savedRequestRepository.save(any(SavedRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SavedRequestResponse updated = savedRequestService.updateNote(20L, 500L, dto);

        assertEquals("Tawarkan paket 350rb", updated.getNote());
    }

    @Test
    void updateNote_Fail_NotFound() {
        when(savedRequestRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                savedRequestService.updateNote(20L, 999L, new UpdateSavedRequestNoteDto("Catatan")));
    }

    @Test
    void updateNote_Fail_NotOwner() {
        when(savedRequestRepository.findById(500L)).thenReturn(Optional.of(savedRequest));

        AppException ex = assertThrows(AppException.class, () ->
                savedRequestService.updateNote(99L, 500L, new UpdateSavedRequestNoteDto("Catatan")));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(savedRequestRepository, never()).save(any());
    }

    @Test
    void deleteSavedRequest_Success() {
        when(savedRequestRepository.findById(500L)).thenReturn(Optional.of(savedRequest));

        savedRequestService.deleteSavedRequest(20L, 500L);

        verify(savedRequestRepository, times(1)).delete(savedRequest);
    }

    @Test
    void deleteSavedRequest_Fail_NotOwner() {
        when(savedRequestRepository.findById(500L)).thenReturn(Optional.of(savedRequest));

        AppException ex = assertThrows(AppException.class, () ->
                savedRequestService.deleteSavedRequest(99L, 500L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(savedRequestRepository, never()).delete(any());
    }
}
