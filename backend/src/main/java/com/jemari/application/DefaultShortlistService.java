
package com.jemari.application;

import com.jemari.application.dto.ApplicantResponse;
import com.jemari.application.dto.ShortlistResponse;
import com.jemari.application.repository.ShortlistRepository;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.request.RequestRepository;
import com.jemari.request.ServiceRequest;
import com.jemari.umkm.UmkmProfile;
import com.jemari.umkm.UmkmProfileRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DefaultShortlistService implements ShortlistService {

    private final ShortlistRepository shortlistRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationService applicationService;
    private final RequestRepository requestRepository;
    private final UmkmProfileRepository umkmProfileRepository;

    public DefaultShortlistService(
            ShortlistRepository shortlistRepository,
            ApplicationRepository applicationRepository,
            ApplicationService applicationService,
            RequestRepository requestRepository,
            UmkmProfileRepository umkmProfileRepository) {
        this.shortlistRepository = shortlistRepository;
        this.applicationRepository = applicationRepository;
        this.applicationService = applicationService;
        this.requestRepository = requestRepository;
        this.umkmProfileRepository = umkmProfileRepository;
    }

    @Override
    public List<ApplicantResponse> getApplicantsByRequest(
            String userEmail, Long requestId) {

        UmkmProfile profile = getUmkmProfile(userEmail);
        ServiceRequest request = getActiveRequest(requestId);

        validateRequestOwnership(request, profile);

        return applicationService.getApplicantDetailsByRequestId(requestId);
    }

    @Override
    @Transactional
    public ShortlistResponse addToShortlist(
            String userEmail, Long applicationId) {

        UmkmProfile profile = getUmkmProfile(userEmail);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pelamar dengan ID " + applicationId + " tidak ditemukan"));

        ServiceRequest request = application.getServiceRequest();

        if (request == null) {
            throw new ResourceNotFoundException(
                    "Lowongan untuk pelamar tidak ditemukan");
        }

        validateRequestOwnership(request, profile);

        if (shortlistRepository.existsByApplication_Id(applicationId)) {
            throw new AppException(
                    "Kandidat sudah ada dalam shortlist",
                    HttpStatus.BAD_REQUEST);
        }

        Shortlist shortlist = new Shortlist();
        shortlist.setApplication(application);
        shortlist.setUmkmProfile(profile);

        Shortlist saved = shortlistRepository.save(shortlist);
        return ShortlistResponse.fromEntity(saved);
    }

    @Override
    public List<ShortlistResponse> getMyShortlists(String userEmail) {
        UmkmProfile profile = getUmkmProfile(userEmail);

        return shortlistRepository.findByUmkmProfile_Id(profile.getId())
                .stream()
                .map(ShortlistResponse::fromEntity)
                .toList();
    }

    @Override
    public ShortlistResponse getShortlistById(
            String userEmail, Long shortlistId) {

        UmkmProfile profile = getUmkmProfile(userEmail);
        Shortlist shortlist = getOwnedShortlist(shortlistId, profile.getId());

        return ShortlistResponse.fromEntity(shortlist);
    }

    @Override
    @Transactional
    public ShortlistResponse updateShortlistNotes(
            String userEmail, Long shortlistId, String notes) {

        UmkmProfile profile = getUmkmProfile(userEmail);
        Shortlist shortlist = getOwnedShortlist(shortlistId, profile.getId());

        shortlist.setNotes(notes != null ? notes.trim() : null);

        Shortlist updated = shortlistRepository.save(shortlist);
        return ShortlistResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public void removeFromShortlist(String userEmail, Long shortlistId) {

        UmkmProfile profile = getUmkmProfile(userEmail);
        Shortlist shortlist = getOwnedShortlist(shortlistId, profile.getId());

        shortlistRepository.delete(shortlist);
    }

    private UmkmProfile getUmkmProfile(String email) {
        return umkmProfileRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Profil UMKM tidak ditemukan"));
    }

    private ServiceRequest getActiveRequest(Long requestId) {
        return requestRepository.findByIdAndActiveTrue(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Lowongan dengan ID " + requestId
                                + " tidak ditemukan atau tidak aktif"));
    }

    private void validateRequestOwnership(
            ServiceRequest request, UmkmProfile profile) {

        if (request.getUmkmProfile() == null
                || !request.getUmkmProfile().getId().equals(profile.getId())) {
            throw new AppException(
                    "Lowongan ini bukan milik Anda",
                    HttpStatus.FORBIDDEN);
        }
    }

    private Shortlist getOwnedShortlist(
            Long shortlistId, Long umkmProfileId) {

        return shortlistRepository
                .findByIdAndUmkmProfile_Id(shortlistId, umkmProfileId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shortlist dengan ID " + shortlistId + " tidak ditemukan"));
    }
}
