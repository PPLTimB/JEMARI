package com.jemari.request.service;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileService;
import com.jemari.request.RequestService;
import com.jemari.request.RequestStatus;
import com.jemari.request.ServiceRequest;
import com.jemari.request.dto.SaveRequestDto;
import com.jemari.request.dto.SavedRequestResponse;
import com.jemari.request.dto.UpdateSavedRequestNoteDto;
import com.jemari.request.entity.SavedRequest;
import com.jemari.request.repository.SavedRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@Transactional
public class DefaultSavedRequestService implements SavedRequestService {

    private final SavedRequestRepository savedRequestRepository;
    private final RequestService requestService;
    private final FreelancerProfileService freelancerProfileService;

    public DefaultSavedRequestService(SavedRequestRepository savedRequestRepository,
                                      RequestService requestService,
                                      FreelancerProfileService freelancerProfileService) {
        this.savedRequestRepository = savedRequestRepository;
        this.requestService = requestService;
        this.freelancerProfileService = freelancerProfileService;
    }

    @Override
    public SavedRequestResponse saveRequest(Long userId, SaveRequestDto dto) {
        FreelancerProfile profile = freelancerProfileService.getOrCreateProfileEntity(userId);
        ServiceRequest request = requestService.getActiveRequestEntityById(dto.getRequestId());

        if (request.getStatus() != RequestStatus.OPEN) {
            throw new AppException(
                    "Request tidak dapat disimpan karena sudah tidak berstatus terbuka",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (savedRequestRepository.existsByFreelancerProfileIdAndRequestId(profile.getId(), request.getId())) {
            throw new AppException(
                    "Request ini sudah ada di daftar tersimpan Anda",
                    HttpStatus.CONFLICT
            );
        }

        SavedRequest savedRequest = new SavedRequest(profile, request, normalizeNote(dto.getNote()));
        SavedRequest saved = savedRequestRepository.save(savedRequest);
        return SavedRequestResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavedRequestResponse> getMySavedRequests(Long userId) {
        return freelancerProfileService.findProfileEntityByUserId(userId)
                .map(profile -> savedRequestRepository
                        .findByFreelancerProfileIdAndRequestActiveTrueOrderByCreatedAtDesc(profile.getId())
                        .stream()
                        .map(SavedRequestResponse::fromEntity)
                        .toList())
                .orElse(Collections.emptyList());
    }

    @Override
    public SavedRequestResponse updateNote(Long userId, Long savedId, UpdateSavedRequestNoteDto dto) {
        SavedRequest savedRequest = getSavedRequestAndValidateOwnership(userId, savedId);
        savedRequest.setNote(normalizeNote(dto != null ? dto.getNote() : null));
        SavedRequest updated = savedRequestRepository.save(savedRequest);
        return SavedRequestResponse.fromEntity(updated);
    }

    @Override
    public void deleteSavedRequest(Long userId, Long savedId) {
        SavedRequest savedRequest = getSavedRequestAndValidateOwnership(userId, savedId);
        savedRequestRepository.delete(savedRequest);
    }

    private SavedRequest getSavedRequestAndValidateOwnership(Long userId, Long savedId) {
        SavedRequest savedRequest = savedRequestRepository.findById(savedId)
                .orElseThrow(() -> new ResourceNotFoundException("Request tersimpan dengan ID " + savedId + " tidak ditemukan"));

        if (savedRequest.getFreelancerProfile() == null
                || savedRequest.getFreelancerProfile().getUser() == null
                || !savedRequest.getFreelancerProfile().getUser().getId().equals(userId)) {
            throw new AppException("Anda tidak memiliki akses untuk mengelola request tersimpan ini", HttpStatus.FORBIDDEN);
        }
        return savedRequest;
    }

    private String normalizeNote(String note) {
        if (note == null) {
            return null;
        }
        String trimmed = note.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
