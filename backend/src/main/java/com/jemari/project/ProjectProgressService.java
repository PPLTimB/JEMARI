package com.jemari.project;

import com.jemari.project.dto.CreateProgressNoteRequest;
import com.jemari.project.dto.ProgressNoteResponse;
import com.jemari.project.dto.ProjectSummaryResponse;
import com.jemari.project.dto.UpdateProgressNoteRequest;

import java.util.List;

public interface ProjectProgressService {

    List<ProjectSummaryResponse> getFreelancerProjects(String userEmail);

    ProjectSummaryResponse getFreelancerProjectById(String userEmail, Long projectId);

    List<ProgressNoteResponse> getProgressNotes(String userEmail, Long projectId);

    ProgressNoteResponse getProgressNoteById(String userEmail, Long projectId, Long noteId);

    ProgressNoteResponse createProgressNote(String userEmail, Long projectId, CreateProgressNoteRequest request);

    ProgressNoteResponse updateProgressNote(String userEmail, Long projectId, Long noteId, UpdateProgressNoteRequest request);

    void deleteProgressNote(String userEmail, Long projectId, Long noteId);
}
