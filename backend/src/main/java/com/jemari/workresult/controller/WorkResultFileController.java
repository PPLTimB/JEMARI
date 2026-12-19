
package com.jemari.workresult.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.user.UserPrincipal;
import com.jemari.workresult.dto.WorkResultFileResponse;
import com.jemari.workresult.entity.WorkResultFile;
import com.jemari.workresult.service.WorkResultFileService;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@RestController
@RequestMapping("/api")
public class WorkResultFileController {

    private final WorkResultFileService workResultFileService;

    private final Path storageDirectory =
            Paths.get("uploads", "work-results")
                    .toAbsolutePath()
                    .normalize();

    public WorkResultFileController(
            WorkResultFileService workResultFileService
    ) {
        this.workResultFileService = workResultFileService;
    }

    // Upload berkas hasil pekerjaan
    @PostMapping(
            value = "/projects/{projectId}/work-results",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<WorkResultFileResponse>> uploadFile(
            @PathVariable Long projectId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) throws IOException {

        WorkResultFile uploadedFile =
                workResultFileService.uploadFile(
                        projectId,
                        principal.getId(),
                        file
                );

        WorkResultFileResponse response =
                WorkResultFileResponse.fromEntity(uploadedFile);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Berkas hasil pekerjaan berhasil diunggah",
                        response
                ));
    }

    // Mengganti berkas hasil pekerjaan
    @PutMapping(
            value = "/work-results/{fileId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<WorkResultFileResponse>> replaceFile(
            @PathVariable Long fileId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) throws IOException {

        WorkResultFile updatedFile =
                workResultFileService.replaceFile(
                        fileId,
                        principal.getId(),
                        file
                );

        WorkResultFileResponse response =
                WorkResultFileResponse.fromEntity(updatedFile);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Berkas hasil pekerjaan berhasil diganti",
                        response
                )
        );
    }

    // Menghapus berkas hasil pekerjaan
    @DeleteMapping("/work-results/{fileId}")
    public ResponseEntity<ApiResponse<Void>> deleteFile(
            @PathVariable Long fileId,
            @AuthenticationPrincipal UserPrincipal principal
    ) throws IOException {

        workResultFileService.deleteFile(
                fileId,
                principal.getId()
        );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Berkas hasil pekerjaan berhasil dihapus",
                        null
                )
        );
    }

    // Melihat daftar berkas hasil pekerjaan
    @GetMapping("/projects/{projectId}/work-results")
    public ResponseEntity<ApiResponse<List<WorkResultFileResponse>>> getFiles(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {

        List<WorkResultFileResponse> files =
                workResultFileService.getFiles(
                        projectId,
                        principal.getId()
                )
                .stream()
                .map(WorkResultFileResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Daftar berkas hasil pekerjaan berhasil diambil",
                        files
                )
        );
    }

    // Mengunduh berkas hasil pekerjaan
    @GetMapping("/work-results/{fileId}/download")
    public ResponseEntity<Resource> downloadFile(
            @PathVariable Long fileId,
            @AuthenticationPrincipal UserPrincipal principal
    ) throws IOException {

        WorkResultFile file =
                workResultFileService.getFile(
                        fileId,
                        principal.getId()
                );

        Path filePath = Paths.get(file.getFilePath())
                .toAbsolutePath()
                .normalize();

        if (!filePath.startsWith(storageDirectory)
                || !Files.isRegularFile(filePath)) {
            throw new IOException("Berkas tidak ditemukan");
        }

        Resource resource = new FileSystemResource(filePath);

        MediaType mediaType;

        try {
            mediaType = MediaType.parseMediaType(file.getContentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        ContentDisposition contentDisposition =
                ContentDisposition.attachment()
                        .filename(
                                file.getOriginalName(),
                                StandardCharsets.UTF_8
                        )
                        .build();

        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(file.getFileSize())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        contentDisposition.toString()
                )
                .body(resource);
    }
}
