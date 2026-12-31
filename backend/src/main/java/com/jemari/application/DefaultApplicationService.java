
package com.jemari.application;

import com.jemari.application.dto.ApplicationResponse;
import com.jemari.application.dto.CreateApplicationDto;
import com.jemari.application.dto.UpdateApplicationDto;
import com.jemari.application.dto.ApplicantResponse;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileRepository;
import com.jemari.request.RequestRepository;
import com.jemari.request.RequestStatus;
import com.jemari.request.ServiceRequest;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class DefaultApplicationService implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final RequestRepository requestRepository;
    private final FreelancerProfileRepository freelancerProfileRepository;
    private final UserRepository userRepository;

    public DefaultApplicationService(
            ApplicationRepository applicationRepository,
            RequestRepository requestRepository,
            FreelancerProfileRepository freelancerProfileRepository,
            UserRepository userRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.requestRepository = requestRepository;
        this.freelancerProfileRepository = freelancerProfileRepository;
        this.userRepository = userRepository;
    }

    @Override
    public ApplicationResponse createApplication(CreateApplicationDto dto, String userEmail) {
        User user = getUserByEmail(userEmail);
        FreelancerProfile profile = getFreelancerProfile(user);

        ServiceRequest request = requestRepository.findByIdAndActiveTrue(dto.getRequestId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Request dengan ID " + dto.getRequestId() + " tidak ditemukan"
                ));

        if (request.getStatus() != RequestStatus.OPEN) {
            throw new AppException("Request sudah tidak terbuka untuk lamaran", HttpStatus.BAD_REQUEST);
        }

        if (applicationRepository.existsByServiceRequestIdAndFreelancerProfileId(
                request.getId(), profile.getId())) {
            throw new AppException(
                    "Anda sudah pernah mengirim lamaran untuk request ini",
                    HttpStatus.CONFLICT
            );
        }

        validateOffer(dto.getOfferedPrice(), dto.getEstimatedDuration());

        Application application = new Application();
        application.setServiceRequest(request);
        application.setFreelancerProfile(profile);
        application.setCoverLetter(dto.getCoverLetter());
        application.setOfferedPrice(dto.getOfferedPrice());
        application.setEstimatedDuration(dto.getEstimatedDuration());
        application.setStatus(ApplicationStatus.PENDING);

        return toResponse(applicationRepository.save(application));
    }

    // PBI 21: Mengambil detail kandidat berdasarkan ID request
    @Override
    @Transactional(readOnly = true)
    public List<ApplicantResponse> getApplicantDetailsByRequestId(Long requestId) {
        return applicationRepository
                .findByServiceRequestIdOrderByCreatedAtDesc(requestId)
                .stream()
                .map(ApplicantResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications(String userEmail) {
        User user = getUserByEmail(userEmail);
        FreelancerProfile profile = getFreelancerProfile(user);

        return applicationRepository
                .findByFreelancerProfileIdOrderByCreatedAtDesc(profile.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponse getApplicationById(Long id, String userEmail) {
        User user = getUserByEmail(userEmail);
        FreelancerProfile profile = getFreelancerProfile(user);

        Application application = applicationRepository
                .findByIdAndFreelancerProfileId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Lamaran dengan ID " + id + " tidak ditemukan"
                ));

        return toResponse(application);
    }

    @Override
    public ApplicationResponse updateApplication(
            Long id,
            UpdateApplicationDto dto,
            String userEmail
    ) {
        User user = getUserByEmail(userEmail);
        FreelancerProfile profile = getFreelancerProfile(user);

        Application application = applicationRepository
                .findByIdAndFreelancerProfileId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Lamaran dengan ID " + id + " tidak ditemukan"
                ));

        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new AppException(
                    "Lamaran hanya dapat diubah selama masih berstatus PENDING",
                    HttpStatus.BAD_REQUEST
            );
        }

        validateOffer(dto.getOfferedPrice(), dto.getEstimatedDuration());

        application.setCoverLetter(dto.getCoverLetter());
        application.setOfferedPrice(dto.getOfferedPrice());
        application.setEstimatedDuration(dto.getEstimatedDuration());

        return toResponse(applicationRepository.save(application));
    }

    @Override
    public void withdrawApplication(Long id, String userEmail) {
        User user = getUserByEmail(userEmail);
        FreelancerProfile profile = getFreelancerProfile(user);

        Application application = applicationRepository
                .findByIdAndFreelancerProfileId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Lamaran dengan ID " + id + " tidak ditemukan"
                ));

        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new AppException(
                    "Hanya lamaran berstatus PENDING yang dapat ditarik",
                    HttpStatus.BAD_REQUEST
            );
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);
        applicationRepository.save(application);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getApplicationsByRequestId(Long requestId) {
        return applicationRepository
                .findByServiceRequestIdOrderByCreatedAtDesc(requestId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pengguna dengan email " + email + " tidak ditemukan"
                ));
    }

    private FreelancerProfile getFreelancerProfile(User user) {
        if (user.getRole() != Role.FREELANCER) {
            throw new AppException(
                    "Fitur ini hanya dapat digunakan oleh freelancer",
                    HttpStatus.FORBIDDEN
            );
        }

        return freelancerProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Profil freelancer tidak ditemukan"
                ));
    }

    private void validateOffer(BigDecimal offeredPrice, Integer estimatedDuration) {
        if (offeredPrice == null || offeredPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException(
                    "Harga penawaran harus lebih besar dari 0",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (estimatedDuration == null || estimatedDuration < 1) {
            throw new AppException(
                    "Estimasi durasi minimal 1 hari",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private ApplicationResponse toResponse(Application application) {
        return new ApplicationResponse(
                application.getId(),
                application.getServiceRequest().getId(),
                application.getServiceRequest().getTitle(),
                application.getCoverLetter(),
                application.getOfferedPrice(),
                application.getEstimatedDuration(),
                application.getStatus(),
                application.getCreatedAt(),
                application.getUpdatedAt()
        );
    }
}
