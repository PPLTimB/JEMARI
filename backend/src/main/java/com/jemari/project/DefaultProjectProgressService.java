package com.jemari.project;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileRepository;
import com.jemari.project.dto.CreateProgressNoteRequest;
import com.jemari.project.dto.ProgressNoteResponse;
import com.jemari.project.dto.ProjectSummaryResponse;
import com.jemari.project.dto.UpdateProgressNoteRequest;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DefaultProjectProgressService implements ProjectProgressService {

    private final ProjectRepository projectRepository;
    private final ProjectProgressNoteRepository progressNoteRepository;
    private final UserRepository userRepository;
    private final FreelancerProfileRepository freelancerProfileRepository;

    public DefaultProjectProgressService(ProjectRepository projectRepository,
                                         ProjectProgressNoteRepository progressNoteRepository,
                                         UserRepository userRepository,
                                         FreelancerProfileRepository freelancerProfileRepository) {
        this.projectRepository = projectRepository;
        this.progressNoteRepository = progressNoteRepository;
        this.userRepository = userRepository;
        this.freelancerProfileRepository = freelancerProfileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectSummaryResponse> getFreelancerProjects(String userEmail) {
        User user = getFreelancerUser(userEmail);
        List<Project> projects = projectRepository.findAssignedToFreelancerUserId(user.getId());
        Map<Long, String> freelancerNameCache = new HashMap<>();

        return projects.stream()
                .map(project -> buildProjectSummary(project, freelancerNameCache))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectSummaryResponse getFreelancerProjectById(String userEmail, Long projectId) {
        User user = getFreelancerUser(userEmail);
        Project project = getProjectWithParticipants(projectId);
        validateFreelancerOwnership(project, user.getId());

        return buildProjectSummary(project, new HashMap<>());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProgressNoteResponse> getProgressNotes(String userEmail, Long projectId) {
        User user = getUserByEmail(userEmail);
        Project project = getProjectWithParticipants(projectId);
        validateParticipantAccess(project, user);

        List<ProjectProgressNote> notes =
                progressNoteRepository.findByProjectIdOrderByCreatedAtDescIdDesc(projectId);
        Map<Long, String> freelancerNameCache = new HashMap<>();

        return notes.stream()
                .map(note -> ProgressNoteResponse.fromEntity(
                        note,
                        resolveFreelancerNameByUserId(
                                note.getFreelancerUser() != null ? note.getFreelancerUser().getId() : null,
                                note.getFreelancerUser(),
                                freelancerNameCache
                        )
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProgressNoteResponse getProgressNoteById(String userEmail, Long projectId, Long noteId) {
        User user = getUserByEmail(userEmail);
        Project project = getProjectWithParticipants(projectId);
        validateParticipantAccess(project, user);

        ProjectProgressNote note = progressNoteRepository.findByIdAndProjectId(noteId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Catatan progres tidak ditemukan"));

        String freelancerName = resolveFreelancerNameByUserId(
                note.getFreelancerUser() != null ? note.getFreelancerUser().getId() : null,
                note.getFreelancerUser(),
                new HashMap<>()
        );
        return ProgressNoteResponse.fromEntity(note, freelancerName);
    }

    @Override
    @Transactional
    public ProgressNoteResponse createProgressNote(String userEmail,
                                                     Long projectId,
                                                     CreateProgressNoteRequest request) {
        User user = getFreelancerUser(userEmail);
        Project project = getProjectWithParticipants(projectId);
        validateFreelancerOwnership(project, user.getId());
        validateProjectEditable(project);

        ValidatedNoteInput input = validateAndNormalizeInput(
                request.getTitle(),
                request.getDescription(),
                request.getProgressPercentage(),
                request.getAttachmentUrl()
        );

        ProjectProgressNote note = new ProjectProgressNote(
                project,
                user,
                input.title(),
                input.description(),
                input.progressPercentage(),
                input.attachmentUrl()
        );

        ProjectProgressNote saved = progressNoteRepository.save(note);
        String freelancerName = resolveFreelancerNameByUserId(user.getId(), user, new HashMap<>());
        return ProgressNoteResponse.fromEntity(saved, freelancerName);
    }

    @Override
    @Transactional
    public ProgressNoteResponse updateProgressNote(String userEmail,
                                                     Long projectId,
                                                     Long noteId,
                                                     UpdateProgressNoteRequest request) {
        User user = getFreelancerUser(userEmail);
        Project project = getProjectWithParticipants(projectId);
        validateFreelancerOwnership(project, user.getId());
        validateProjectEditable(project);

        ProjectProgressNote note = progressNoteRepository.findByIdAndProjectId(noteId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Catatan progres tidak ditemukan"));

        ValidatedNoteInput input = validateAndNormalizeInput(
                request.getTitle(),
                request.getDescription(),
                request.getProgressPercentage(),
                request.getAttachmentUrl()
        );

        note.setTitle(input.title());
        note.setDescription(input.description());
        note.setProgressPercentage(input.progressPercentage());
        note.setAttachmentUrl(input.attachmentUrl());

        ProjectProgressNote updated = progressNoteRepository.save(note);
        String freelancerName = resolveFreelancerNameByUserId(user.getId(), user, new HashMap<>());
        return ProgressNoteResponse.fromEntity(updated, freelancerName);
    }

    @Override
    @Transactional
    public void deleteProgressNote(String userEmail, Long projectId, Long noteId) {
        User user = getFreelancerUser(userEmail);
        Project project = getProjectWithParticipants(projectId);
        validateFreelancerOwnership(project, user.getId());
        validateProjectEditable(project);

        ProjectProgressNote note = progressNoteRepository.findByIdAndProjectId(noteId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Catatan progres tidak ditemukan"));

        progressNoteRepository.delete(note);
    }

    private ProjectSummaryResponse buildProjectSummary(Project project, Map<Long, String> freelancerNameCache) {
        long count = progressNoteRepository.countByProjectId(project.getId());
        ProjectProgressNote latestNote = progressNoteRepository
                .findFirstByProjectIdOrderByCreatedAtDescIdDesc(project.getId())
                .orElse(null);
        String freelancerName = resolveProjectFreelancerName(project, freelancerNameCache);
        return ProjectSummaryResponse.fromEntity(project, freelancerName, count, latestNote);
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Pengguna tidak ditemukan"));
    }

    private User getFreelancerUser(String email) {
        User user = getUserByEmail(email);
        if (user.getRole() != Role.FREELANCER) {
            throw new AppException(
                    "Hanya akun Freelancer yang dapat mengelola catatan progres pekerjaan",
                    HttpStatus.FORBIDDEN
            );
        }
        return user;
    }

    private Project getProjectWithParticipants(Long projectId) {
        return projectRepository.findByIdWithParticipants(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyek tidak ditemukan"));
    }

    private void validateFreelancerOwnership(Project project, Long userId) {
        if (!isFreelancerOwner(project, userId)) {
            throw new AppException("Anda tidak memiliki akses ke proyek ini", HttpStatus.FORBIDDEN);
        }
    }

    private void validateParticipantAccess(Project project, User user) {
        if (user.getRole() == Role.FREELANCER && isFreelancerOwner(project, user.getId())) {
            return;
        }
        if (user.getRole() == Role.UMKM && isUmkmOwner(project, user.getId())) {
            return;
        }
        throw new AppException("Anda tidak memiliki akses untuk melihat progres proyek ini", HttpStatus.FORBIDDEN);
    }

    private boolean isFreelancerOwner(Project project, Long userId) {
        if (project.getServicePackage() != null
                && userId.equals(project.getServicePackage().getFreelancerId())) {
            return true;
        }
        return project.getApplication() != null
                && project.getApplication().getFreelancerProfile() != null
                && project.getApplication().getFreelancerProfile().getUser() != null
                && userId.equals(project.getApplication().getFreelancerProfile().getUser().getId());
    }

    private boolean isUmkmOwner(Project project, Long userId) {
        return project.getUmkmProfile() != null
                && project.getUmkmProfile().getUser() != null
                && userId.equals(project.getUmkmProfile().getUser().getId());
    }

    private void validateProjectEditable(Project project) {
        if (project.getStatus() == ProjectStatus.DIBATALKAN
                || project.getStatus() == ProjectStatus.SELESAI) {
            throw new AppException(
                    "Catatan progres tidak dapat dikelola pada proyek yang selesai atau dibatalkan",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private ValidatedNoteInput validateAndNormalizeInput(String title,
                                                         String description,
                                                         Integer progressPercentage,
                                                         String attachmentUrl) {
        if (title == null || title.trim().isEmpty()) {
            throw new AppException("Judul catatan progres wajib diisi", HttpStatus.BAD_REQUEST);
        }
        String normalizedTitle = title.trim();
        if (normalizedTitle.length() > 150) {
            throw new AppException("Judul catatan progres maksimal 150 karakter", HttpStatus.BAD_REQUEST);
        }

        if (description == null || description.trim().isEmpty()) {
            throw new AppException("Deskripsi catatan progres wajib diisi", HttpStatus.BAD_REQUEST);
        }
        String normalizedDescription = description.trim();
        if (normalizedDescription.length() > 5000) {
            throw new AppException("Deskripsi catatan progres maksimal 5000 karakter", HttpStatus.BAD_REQUEST);
        }

        int normalizedPercentage = progressPercentage != null ? progressPercentage : 0;
        if (normalizedPercentage < 0 || normalizedPercentage > 100) {
            throw new AppException("Persentase progres harus antara 0 hingga 100", HttpStatus.BAD_REQUEST);
        }

        String normalizedAttachmentUrl = null;
        if (attachmentUrl != null && !attachmentUrl.trim().isEmpty()) {
            normalizedAttachmentUrl = attachmentUrl.trim();
            if (normalizedAttachmentUrl.length() > 500) {
                throw new AppException("Tautan lampiran maksimal 500 karakter", HttpStatus.BAD_REQUEST);
            }
            String lower = normalizedAttachmentUrl.toLowerCase();
            if (!(lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("/"))) {
                throw new AppException(
                        "Tautan lampiran harus diawali http://, https://, atau /",
                        HttpStatus.BAD_REQUEST
                );
            }
        }

        return new ValidatedNoteInput(
                normalizedTitle,
                normalizedDescription,
                normalizedPercentage,
                normalizedAttachmentUrl
        );
    }

    private String resolveProjectFreelancerName(Project project, Map<Long, String> cache) {
        if (project.getApplication() != null && project.getApplication().getFreelancerProfile() != null) {
            return project.getApplication().getFreelancerProfile().getFullName();
        }
        if (project.getServicePackage() != null && project.getServicePackage().getFreelancerId() != null) {
            return resolveFreelancerNameByUserId(project.getServicePackage().getFreelancerId(), null, cache);
        }
        return "Freelancer JEMARI";
    }

    private String resolveFreelancerNameByUserId(Long userId, User user, Map<Long, String> cache) {
        if (userId == null) {
            return "Freelancer JEMARI";
        }
        if (cache.containsKey(userId)) {
            return cache.get(userId);
        }
        String resolved = freelancerProfileRepository.findByUserId(userId)
                .map(FreelancerProfile::getFullName)
                .filter(name -> name != null && !name.isBlank())
                .orElseGet(() -> {
                    if (user != null && user.getEmail() != null) {
                        int atIdx = user.getEmail().indexOf('@');
                        return atIdx > 0 ? user.getEmail().substring(0, atIdx) : user.getEmail();
                    }
                    return "Freelancer JEMARI";
                });
        cache.put(userId, resolved);
        return resolved;
    }

    private record ValidatedNoteInput(
            String title,
            String description,
            int progressPercentage,
            String attachmentUrl
    ) {
    }
}
