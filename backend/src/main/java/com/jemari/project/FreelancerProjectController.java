package com.jemari.project;

import com.jemari.common.dto.ApiResponse;
import com.jemari.project.dto.ProjectSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/freelancer/projects")
@PreAuthorize("hasRole('FREELANCER')")
public class FreelancerProjectController {

    private final ProjectProgressService projectProgressService;

    public FreelancerProjectController(ProjectProgressService projectProgressService) {
        this.projectProgressService = projectProgressService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProjectSummaryResponse>>> getMyProjects(Authentication authentication) {
        List<ProjectSummaryResponse> projects = projectProgressService.getFreelancerProjects(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Daftar proyek freelancer berhasil diambil", projects));
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ApiResponse<ProjectSummaryResponse>> getMyProjectById(
            @PathVariable Long projectId,
            Authentication authentication) {
        ProjectSummaryResponse project = projectProgressService.getFreelancerProjectById(
                authentication.getName(), projectId
        );
        return ResponseEntity.ok(ApiResponse.ok("Detail proyek berhasil diambil", project));
    }
}
