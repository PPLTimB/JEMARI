package com.jemari.request.service;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileService;
import com.jemari.request.RequestService;
import com.jemari.request.RequestStatus;
import com.jemari.request.ServiceRequest;
import com.jemari.request.dto.AnswerClarificationQuestionDto;
import com.jemari.request.dto.ClarificationQuestionResponse;
import com.jemari.request.dto.CreateClarificationQuestionDto;
import com.jemari.request.dto.UpdateClarificationQuestionDto;
import com.jemari.request.entity.ClarificationQuestion;
import com.jemari.request.repository.ClarificationQuestionRepository;
import com.jemari.user.Role;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class DefaultClarificationQuestionService implements ClarificationQuestionService {

    private final ClarificationQuestionRepository clarificationQuestionRepository;
    private final RequestService requestService;
    private final FreelancerProfileService freelancerProfileService;

    public DefaultClarificationQuestionService(ClarificationQuestionRepository clarificationQuestionRepository,
                                               RequestService requestService,
                                               FreelancerProfileService freelancerProfileService) {
        this.clarificationQuestionRepository = clarificationQuestionRepository;
        this.requestService = requestService;
        this.freelancerProfileService = freelancerProfileService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClarificationQuestionResponse> getQuestionsByRequestId(Long requestId) {
        requestService.getActiveRequestEntityById(requestId);
        return clarificationQuestionRepository.findByRequestIdOrderByCreatedAtAsc(requestId)
                .stream()
                .map(ClarificationQuestionResponse::fromEntity)
                .toList();
    }

    @Override
    public ClarificationQuestionResponse askQuestion(Long userId, Long requestId, CreateClarificationQuestionDto dto) {
        ServiceRequest request = requestService.getActiveRequestEntityById(requestId);
        validateRequestIsOpen(request);

        FreelancerProfile profile = freelancerProfileService.getOrCreateProfileEntity(userId);
        if (profile.getUser() != null && profile.getUser().getRole() != null
                && profile.getUser().getRole() != Role.FREELANCER) {
            throw new AppException("Hanya Freelancer yang dapat mengajukan pertanyaan klarifikasi", HttpStatus.FORBIDDEN);
        }

        String normalizedQuestion = normalizeRequiredText(dto != null ? dto.getQuestion() : null, "Pertanyaan klarifikasi wajib diisi");

        ClarificationQuestion entity = new ClarificationQuestion(request, profile, normalizedQuestion);
        ClarificationQuestion saved = clarificationQuestionRepository.save(entity);

        // TODO: Hubungkan dengan NotificationService untuk mengirim notifikasi ke UMKM pemilik request saat PBI-25 tersedia

        return ClarificationQuestionResponse.fromEntity(saved);
    }

    @Override
    public ClarificationQuestionResponse updateQuestion(Long userId,
                                                        Long requestId,
                                                        Long questionId,
                                                        UpdateClarificationQuestionDto dto) {
        ServiceRequest request = requestService.getActiveRequestEntityById(requestId);
        validateRequestIsOpen(request);

        ClarificationQuestion entity = getQuestionAndValidateFreelancerOwnership(userId, requestId, questionId);

        if (entity.isAnswered()) {
            throw new AppException("Pertanyaan yang sudah dijawab tidak dapat diubah", HttpStatus.BAD_REQUEST);
        }

        String normalizedQuestion = normalizeRequiredText(dto != null ? dto.getQuestion() : null, "Pertanyaan klarifikasi wajib diisi");
        entity.setQuestion(normalizedQuestion);

        ClarificationQuestion updated = clarificationQuestionRepository.save(entity);
        return ClarificationQuestionResponse.fromEntity(updated);
    }

    @Override
    public void deleteQuestion(Long userId, Long requestId, Long questionId) {
        ServiceRequest request = requestService.getActiveRequestEntityById(requestId);
        validateRequestIsOpen(request);

        ClarificationQuestion entity = getQuestionAndValidateFreelancerOwnership(userId, requestId, questionId);

        if (entity.isAnswered()) {
            throw new AppException("Pertanyaan yang sudah dijawab tidak dapat dihapus", HttpStatus.BAD_REQUEST);
        }

        clarificationQuestionRepository.delete(entity);
    }

    @Override
    public ClarificationQuestionResponse answerQuestion(Long userId,
                                                        Long requestId,
                                                        Long questionId,
                                                        AnswerClarificationQuestionDto dto) {
        ServiceRequest request = requestService.getActiveRequestEntityById(requestId);
        validateRequestIsOpen(request);
        validateUmkmOwnership(userId, request);

        ClarificationQuestion entity = clarificationQuestionRepository.findByIdAndRequestId(questionId, requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Pertanyaan klarifikasi dengan ID " + questionId + " tidak ditemukan"));

        String normalizedAnswer = normalizeRequiredText(dto != null ? dto.getAnswer() : null, "Jawaban klarifikasi wajib diisi");
        entity.setAnswer(normalizedAnswer);
        entity.setAnsweredAt(LocalDateTime.now());

        ClarificationQuestion saved = clarificationQuestionRepository.save(entity);

        // TODO: Hubungkan dengan NotificationService untuk mengirim notifikasi ke Freelancer penanya saat PBI-25 tersedia

        return ClarificationQuestionResponse.fromEntity(saved);
    }

    private void validateRequestIsOpen(ServiceRequest request) {
        if (request.getStatus() != RequestStatus.OPEN) {
            throw new AppException(
                    "Pertanyaan klarifikasi hanya dapat dikelola pada request berstatus OPEN",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private ClarificationQuestion getQuestionAndValidateFreelancerOwnership(Long userId, Long requestId, Long questionId) {
        ClarificationQuestion entity = clarificationQuestionRepository.findByIdAndRequestId(questionId, requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Pertanyaan klarifikasi dengan ID " + questionId + " tidak ditemukan"));

        if (entity.getFreelancerProfile() == null
                || entity.getFreelancerProfile().getUser() == null
                || !entity.getFreelancerProfile().getUser().getId().equals(userId)) {
            throw new AppException("Anda tidak memiliki akses untuk mengelola pertanyaan klarifikasi ini", HttpStatus.FORBIDDEN);
        }

        if (entity.getFreelancerProfile().getUser().getRole() != null
                && entity.getFreelancerProfile().getUser().getRole() != Role.FREELANCER) {
            throw new AppException("Hanya Freelancer yang dapat mengelola pertanyaan klarifikasi", HttpStatus.FORBIDDEN);
        }

        return entity;
    }

    private void validateUmkmOwnership(Long userId, ServiceRequest request) {
        if (request.getUmkmProfile() == null
                || request.getUmkmProfile().getUser() == null
                || !request.getUmkmProfile().getUser().getId().equals(userId)) {
            throw new AppException(
                    "Hanya UMKM pemilik request yang dapat menjawab pertanyaan pada request ini",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    private String normalizeRequiredText(String rawText, String emptyMessage) {
        if (rawText == null || rawText.trim().isEmpty()) {
            throw new AppException(emptyMessage, HttpStatus.BAD_REQUEST);
        }
        return rawText.trim();
    }
}
