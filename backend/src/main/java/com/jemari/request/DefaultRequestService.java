package com.jemari.request;

import com.jemari.common.dto.ErrorDetail;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileService;
import com.jemari.request.dto.CreateRequestDto;
import com.jemari.request.dto.RequestReferencePhotoResponse;
import com.jemari.request.dto.RequestResponse;
import com.jemari.request.dto.UpdateRequestDto;
import com.jemari.request.entity.SavedRequest;
import com.jemari.request.repository.SavedRequestRepository;
import com.jemari.request.service.RequestReferencePhotoService;
import com.jemari.umkm.UmkmProfile;
import com.jemari.umkm.UmkmProfileRepository;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class DefaultRequestService implements RequestService {

    private final RequestRepository requestRepository;
    private final UmkmProfileRepository umkmProfileRepository;
    private final UserRepository userRepository;
    private final RequestReferencePhotoService requestReferencePhotoService;
    private final FreelancerProfileService freelancerProfileService;
    private final SavedRequestRepository savedRequestRepository;

    public DefaultRequestService(RequestRepository requestRepository,
                                 UmkmProfileRepository umkmProfileRepository,
                                 UserRepository userRepository) {
        this(requestRepository, umkmProfileRepository, userRepository, null, null, null);
    }

    @Autowired
    public DefaultRequestService(RequestRepository requestRepository,
                                 UmkmProfileRepository umkmProfileRepository,
                                 UserRepository userRepository,
                                 RequestReferencePhotoService requestReferencePhotoService,
                                 FreelancerProfileService freelancerProfileService,
                                 SavedRequestRepository savedRequestRepository) {
        this.requestRepository = requestRepository;
        this.umkmProfileRepository = umkmProfileRepository;
        this.userRepository = userRepository;
        this.requestReferencePhotoService = requestReferencePhotoService;
        this.freelancerProfileService = freelancerProfileService;
        this.savedRequestRepository = savedRequestRepository;
    }

    @Override
    public RequestResponse createRequest(CreateRequestDto dto, String userEmail) {
        User user = getUserByEmail(userEmail);

        if (user.getRole() != Role.UMKM && user.getRole() != Role.ADMIN) {
            throw new AppException("Hanya pengguna dengan peran UMKM yang dapat membuat request kebutuhan", HttpStatus.FORBIDDEN);
        }

        if (dto.getBudget().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException("Anggaran harus lebih besar dari 0", HttpStatus.BAD_REQUEST);
        }

        if (dto.getDeadline().isBefore(LocalDate.now())) {
            throw new AppException("Tenggat waktu tidak boleh tanggal lampau", HttpStatus.BAD_REQUEST);
        }

        UmkmProfile profile = umkmProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UmkmProfile newProfile = new UmkmProfile();
                    newProfile.setUser(user);
                    newProfile.setBusinessName("UMKM " + (user.getEmail().contains("@") ? user.getEmail().split("@")[0] : user.getEmail()));
                    newProfile.setCategory(dto.getCategory());
                    newProfile.setActive(true);
                    return umkmProfileRepository.save(newProfile);
                });

        ServiceRequest serviceRequest = new ServiceRequest(
                profile,
                dto.getTitle(),
                dto.getCategory(),
                dto.getDescription(),
                dto.getBudget(),
                dto.getDeadline()
        );

        ServiceRequest saved = requestRepository.save(serviceRequest);
        return RequestResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RequestResponse> getMyRequests(String userEmail) {
        User user = getUserByEmail(userEmail);

        return umkmProfileRepository.findByUserId(user.getId())
                .map(profile -> requestRepository.findByUmkmProfileIdAndActiveTrueOrderByCreatedAtDesc(profile.getId())
                        .stream()
                        .map(RequestResponse::fromEntity)
                        .toList())
                .orElse(Collections.emptyList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RequestResponse> getAllOpenRequests(String category) {
        List<ServiceRequest> requests;
        if (category != null && !category.trim().isEmpty()) {
            requests = requestRepository.findByCategoryIgnoreCaseAndStatusAndActiveTrueOrderByCreatedAtDesc(category.trim(), RequestStatus.OPEN);
        } else {
            requests = requestRepository.findByStatusAndActiveTrueOrderByCreatedAtDesc(RequestStatus.OPEN);
        }

        return requests.stream()
                .map(RequestResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RequestResponse> searchOpenRequests(String keyword,
                                                    String category,
                                                    BigDecimal budgetMin,
                                                    BigDecimal budgetMax,
                                                    String sort,
                                                    Long viewerUserId) {
        validateBudgetRange(budgetMin, budgetMax);

        Specification<ServiceRequest> spec = RequestSpecifications.openRequestsFilter(
                keyword, category, budgetMin, budgetMax
        );
        Sort sortOrder = resolveSortOrder(sort);

        List<ServiceRequest> requests = requestRepository.findAll(spec, sortOrder);
        if (requests.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, SavedRequest> savedByRequestId = resolveSavedMapForUser(
                viewerUserId,
                requests.stream().map(ServiceRequest::getId).toList()
        );

        return requests.stream()
                .map(req -> {
                    RequestResponse dto = RequestResponse.fromEntity(req);
                    applySavedInfo(dto, savedByRequestId.get(req.getId()));
                    return dto;
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RequestResponse getRequestById(Long id) {
        ServiceRequest request = getActiveRequestById(id);
        RequestResponse dto = RequestResponse.fromEntity(request);
        enrichWithReferencePhotos(dto, id);
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public RequestResponse getRequestDetailForFreelancer(Long id, Long viewerUserId) {
        ServiceRequest request = getActiveRequestById(id);
        RequestResponse dto = RequestResponse.fromEntity(request);
        enrichWithReferencePhotos(dto, id);

        if (viewerUserId != null && freelancerProfileService != null && savedRequestRepository != null) {
            Optional<FreelancerProfile> profileOpt = freelancerProfileService.findProfileEntityByUserId(viewerUserId);
            if (profileOpt.isPresent()) {
                savedRequestRepository.findByFreelancerProfileIdAndRequestId(profileOpt.get().getId(), id)
                        .ifPresent(saved -> applySavedInfo(dto, saved));
            }
        }
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceRequest getActiveRequestEntityById(Long id) {
        return getActiveRequestById(id);
    }

    @Override
    public RequestResponse updateRequest(Long id, UpdateRequestDto dto, String userEmail) {
        ServiceRequest request = getActiveRequestById(id);
        validateOwnership(request, userEmail);

        if (request.getStatus() != RequestStatus.OPEN) {
            throw new AppException(
                    "Request tidak dapat diubah karena saat ini sedang berjalan atau telah ditutup (Status: " + request.getStatus() + ")",
                    HttpStatus.BAD_REQUEST);
        }

        if (dto.getBudget().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException("Anggaran harus lebih besar dari 0", HttpStatus.BAD_REQUEST);
        }

        if (dto.getDeadline().isBefore(LocalDate.now())) {
            throw new AppException("Tenggat waktu tidak boleh tanggal lampau", HttpStatus.BAD_REQUEST);
        }

        request.setTitle(dto.getTitle());
        request.setCategory(dto.getCategory());
        request.setDescription(dto.getDescription());
        request.setBudget(dto.getBudget());
        request.setDeadline(dto.getDeadline());

        ServiceRequest updated = requestRepository.save(request);
        return RequestResponse.fromEntity(updated);
    }

    @Override
    public RequestResponse closeRequest(Long id, String userEmail) {
        ServiceRequest request = getActiveRequestById(id);
        validateOwnership(request, userEmail);

        if (request.getStatus() == RequestStatus.CLOSED) {
            throw new AppException("Request sudah ditutup sebelumnya", HttpStatus.BAD_REQUEST);
        }

        if (request.getStatus() != RequestStatus.OPEN) {
            throw new AppException(
                    "Request tidak dapat ditutup karena sedang dalam proses pengerjaan (Status: " + request.getStatus() + ")",
                    HttpStatus.BAD_REQUEST);
        }

        request.setStatus(RequestStatus.CLOSED);
        ServiceRequest saved = requestRepository.save(request);
        return RequestResponse.fromEntity(saved);
    }

    @Override
    public void deleteRequest(Long id, String userEmail) {
        ServiceRequest request = getActiveRequestById(id);
        validateOwnership(request, userEmail);

        if (request.getStatus() == RequestStatus.IN_PROGRESS) {
            throw new AppException("Request sedang dikerjakan sebagai proyek dan tidak dapat dihapus", HttpStatus.BAD_REQUEST);
        }

        request.setActive(false);
        requestRepository.save(request);
    }

    private ServiceRequest getActiveRequestById(Long id) {
        return requestRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Request dengan ID " + id + " tidak ditemukan"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Pengguna dengan email " + email + " tidak ditemukan"));
    }

    private void validateOwnership(ServiceRequest request, String userEmail) {
        User user = getUserByEmail(userEmail);

        if (user.getRole() == Role.ADMIN) {
            return;
        }

        if (request.getUmkmProfile() == null ||
                request.getUmkmProfile().getUser() == null ||
                !request.getUmkmProfile().getUser().getId().equals(user.getId())) {
            throw new AppException("Anda tidak memiliki hak akses untuk mengelola request ini", HttpStatus.FORBIDDEN);
        }
    }

    private void validateBudgetRange(BigDecimal budgetMin, BigDecimal budgetMax) {
        List<ErrorDetail> errors = new ArrayList<>();
        if (budgetMin != null && budgetMin.compareTo(BigDecimal.ZERO) < 0) {
            errors.add(new ErrorDetail("budgetMin", "Budget minimum tidak boleh bernilai negatif"));
        }
        if (budgetMax != null && budgetMax.compareTo(BigDecimal.ZERO) < 0) {
            errors.add(new ErrorDetail("budgetMax", "Budget maksimum tidak boleh bernilai negatif"));
        }
        if (budgetMin != null && budgetMax != null && budgetMin.compareTo(budgetMax) > 0) {
            errors.add(new ErrorDetail("budgetMin", "Budget minimum tidak boleh lebih besar dari budget maksimum"));
        }
        if (!errors.isEmpty()) {
            throw new AppException("Validasi filter anggaran gagal", HttpStatus.BAD_REQUEST, errors);
        }
    }

    private Sort resolveSortOrder(String sortParam) {
        if (!StringUtils.hasText(sortParam)) {
            return Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
        }
        return switch (sortParam.trim().toLowerCase()) {
            case "deadline", "tenggat" ->
                    Sort.by(Sort.Direction.ASC, "deadline").and(Sort.by(Sort.Direction.DESC, "createdAt"));
            case "budget_asc", "termurah", "harga_asc" ->
                    Sort.by(Sort.Direction.ASC, "budget").and(Sort.by(Sort.Direction.DESC, "createdAt"));
            case "budget_desc", "termahal", "harga_desc" ->
                    Sort.by(Sort.Direction.DESC, "budget").and(Sort.by(Sort.Direction.DESC, "createdAt"));
            default ->
                    Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
        };
    }

    private Map<Long, SavedRequest> resolveSavedMapForUser(Long viewerUserId, List<Long> requestIds) {
        if (viewerUserId == null || requestIds.isEmpty()
                || freelancerProfileService == null || savedRequestRepository == null) {
            return Collections.emptyMap();
        }
        Optional<FreelancerProfile> profileOpt = freelancerProfileService.findProfileEntityByUserId(viewerUserId);
        if (profileOpt.isEmpty()) {
            return Collections.emptyMap();
        }
        return savedRequestRepository.findByFreelancerProfileIdAndRequestIdIn(profileOpt.get().getId(), requestIds)
                .stream()
                .collect(Collectors.toMap(sr -> sr.getRequest().getId(), Function.identity(), (a, b) -> a));
    }

    private void applySavedInfo(RequestResponse dto, SavedRequest saved) {
        if (saved != null) {
            dto.setSaved(true);
            dto.setSavedRequestId(saved.getId());
            dto.setSavedNote(saved.getNote());
        }
    }

    private void enrichWithReferencePhotos(RequestResponse dto, Long requestId) {
        if (requestReferencePhotoService == null) {
            return;
        }
        List<RequestReferencePhotoResponse> photos = requestReferencePhotoService.getPhotos(requestId);
        dto.setReferencePhotos(photos);
    }
}
