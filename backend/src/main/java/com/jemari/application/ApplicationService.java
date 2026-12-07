package com.jemari.application;

import java.util.List;

import com.jemari.application.dto.CreateApplicationDto;
import com.jemari.application.dto.UpdateApplicationDto;
import com.jemari.application.dto.ApplicationResponse;
import com.jemari.application.dto.ApplicantResponse;

public interface ApplicationService {

    ApplicationResponse createApplication(CreateApplicationDto dto, String userEmail);

    List<ApplicationResponse> getMyApplications(String userEmail);

    ApplicationResponse getApplicationById(Long id, String userEmail);

    ApplicationResponse updateApplication(Long id, UpdateApplicationDto dto, String userEmail);

    void withdrawApplication(Long id, String userEmail);

    List<ApplicationResponse> getApplicationsByRequestId(Long requestId);
    List<ApplicantResponse> getApplicantDetailsByRequestId(Long requestId);
}