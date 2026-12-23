
package com.jemari.workresult.service;

import com.jemari.project.Project;
import com.jemari.project.ProjectRepository;
import com.jemari.workresult.entity.ApprovalStatus;
import com.jemari.workresult.entity.WorkResultFile;
import com.jemari.workresult.repository.WorkResultFileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class WorkResultFileService {

    private final WorkResultFileRepository fileRepository;
    private final ProjectRepository projectRepository;

    private final Path storageDirectory =
            Paths.get("uploads", "work-results")
                    .toAbsolutePath()
                    .normalize();

    private static final long MAX_FILE_SIZE = 20 * 1024 * 1024;

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/zip",
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    public WorkResultFileService(
            WorkResultFileRepository fileRepository,
            ProjectRepository projectRepository
    ) throws IOException {
        this.fileRepository = fileRepository;
        this.projectRepository = projectRepository;
        Files.createDirectories(storageDirectory);
    }

    // Upload hanya boleh dilakukan freelancer pemilik proyek
    @Transactional
    public WorkResultFile uploadFile(
            Long projectId,
            Long freelancerId,
            MultipartFile file
    ) throws IOException {

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Proyek tidak ditemukan"));

        validateFreelancerOwnership(project, freelancerId);
        validateFile(file);

        String originalName = cleanFileName(file.getOriginalFilename());
        String extension = getExtension(originalName);
        String storedName = UUID.randomUUID() + extension;

        Path targetPath = storageDirectory
                .resolve(storedName)
                .normalize();

        if (!targetPath.startsWith(storageDirectory)) {
            throw new IllegalArgumentException(
                    "Lokasi file tidak valid"
            );
        }

        Files.copy(file.getInputStream(), targetPath);

        try {
            WorkResultFile resultFile = new WorkResultFile();
            resultFile.setProject(project);
            resultFile.setOriginalName(originalName);
            resultFile.setStoredName(storedName);
            resultFile.setFilePath(targetPath.toString());
            resultFile.setContentType(file.getContentType());
            resultFile.setFileSize(file.getSize());
            resultFile.setApprovalStatus(ApprovalStatus.PENDING);

            return fileRepository.save(resultFile);

        } catch (RuntimeException e) {
            Files.deleteIfExists(targetPath);
            throw e;
        }
    }

    // Mengganti berkas selama belum disetujui
    @Transactional
    public WorkResultFile replaceFile(
            Long fileId,
            Long freelancerId,
            MultipartFile newFile
    ) throws IOException {

        WorkResultFile resultFile = fileRepository.findById(fileId)
                .orElseThrow(() ->
                        new RuntimeException("Berkas tidak ditemukan"));

        validateFreelancerOwnership(
                resultFile.getProject(),
                freelancerId
        );

        validatePendingStatus(resultFile);
        validateFile(newFile);

        String originalName = cleanFileName(newFile.getOriginalFilename());
        String extension = getExtension(originalName);
        String storedName = UUID.randomUUID() + extension;

        Path targetPath = storageDirectory
                .resolve(storedName)
                .normalize();

        if (!targetPath.startsWith(storageDirectory)) {
            throw new IllegalArgumentException(
                    "Lokasi file tidak valid"
            );
        }

        String oldFilePath = resultFile.getFilePath();

        Files.copy(newFile.getInputStream(), targetPath);

        try {
            resultFile.setOriginalName(originalName);
            resultFile.setStoredName(storedName);
            resultFile.setFilePath(targetPath.toString());
            resultFile.setContentType(newFile.getContentType());
            resultFile.setFileSize(newFile.getSize());

            WorkResultFile updatedFile = fileRepository.save(resultFile);

            // Hapus file lama setelah metadata berhasil disimpan
            Files.deleteIfExists(Paths.get(oldFilePath));

            return updatedFile;

        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(targetPath);
            throw e;
        }
    }

    // Menghapus berkas selama belum disetujui
    @Transactional
    public void deleteFile(
            Long fileId,
            Long freelancerId
    ) throws IOException {

        WorkResultFile resultFile = fileRepository.findById(fileId)
                .orElseThrow(() ->
                        new RuntimeException("Berkas tidak ditemukan"));

        validateFreelancerOwnership(
                resultFile.getProject(),
                freelancerId
        );

        validatePendingStatus(resultFile);

        Path filePath = Paths.get(resultFile.getFilePath());

        fileRepository.delete(resultFile);

        Files.deleteIfExists(filePath);
    }

    // Freelancer dan UMKM pemilik proyek boleh melihat daftar
    @Transactional(readOnly = true)
    public List<WorkResultFile> getFiles(
            Long projectId,
            Long userId
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Proyek tidak ditemukan"));

        validateProjectAccess(project, userId);

        return fileRepository
                .findByProjectIdOrderByUploadedAtDesc(projectId);
    }

    @Transactional
    public void approveAllByProject(Long projectId) {
        List<WorkResultFile> files =
                fileRepository.findByProjectIdOrderByUploadedAtDesc(projectId);
        files.forEach(file -> file.setApprovalStatus(ApprovalStatus.APPROVED));
        fileRepository.saveAll(files);
    }

    // Freelancer dan UMKM pemilik proyek boleh melihat berkas
    @Transactional(readOnly = true)
    public WorkResultFile getFile(
            Long fileId,
            Long userId
    ) {
        WorkResultFile resultFile = fileRepository.findById(fileId)
                .orElseThrow(() ->
                        new RuntimeException("Berkas tidak ditemukan"));

        validateProjectAccess(resultFile.getProject(), userId);

        return resultFile;
    }

    // Validasi khusus freelancer sebagai pemilik proyek
    private void validateFreelancerOwnership(
            Project project,
            Long freelancerId
    ) {
        Long ownerId = project.getServicePackage().getFreelancerId();

        if (!freelancerId.equals(ownerId)) {
            throw new RuntimeException(
                    "Akses ditolak: Proyek bukan milik freelancer ini"
            );
        }
    }

    // Validasi akses freelancer atau UMKM pemilik proyek
    private void validateProjectAccess(
            Project project,
            Long userId
    ) {
        Long freelancerId =
                project.getServicePackage().getFreelancerId();

        Long umkmUserId =
                project.getUmkmProfile().getUser().getId();

        boolean isFreelancer = userId.equals(freelancerId);
        boolean isUmkm = userId.equals(umkmUserId);

        if (!isFreelancer && !isUmkm) {
            throw new RuntimeException(
                    "Akses ditolak: Anda bukan pemilik proyek"
            );
        }
    }

    // Validasi status persetujuan berkas
    private void validatePendingStatus(WorkResultFile resultFile) {
        if (resultFile.getApprovalStatus() == ApprovalStatus.APPROVED) {
            throw new RuntimeException(
                    "Berkas sudah disetujui sehingga tidak dapat diganti atau dihapus"
            );
        }
    }

    // Membersihkan nama file dari path direktori
    private String cleanFileName(String filename) {
        if (filename == null || filename.isBlank()) {
            return "file";
        }

        filename = filename.replace("\\", "/");

        return filename.substring(
                filename.lastIndexOf("/") + 1
        );
    }

    // Validasi file
    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "File tidak boleh kosong"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Ukuran file maksimal 20 MB"
            );
        }

        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException(
                    "Format file tidak didukung"
            );
        }
    }

    private String getExtension(String filename) {
        int lastDot = filename.lastIndexOf(".");

        if (lastDot < 0) {
            return "";
        }

        return filename.substring(lastDot).toLowerCase();
    }
}
