package com.jemari.request;

import com.jemari.request.dto.CreateRequestDto;
import com.jemari.request.dto.RequestResponse;
import com.jemari.request.dto.UpdateRequestDto;

import java.math.BigDecimal;
import java.util.List;

public interface RequestService {

    RequestResponse createRequest(CreateRequestDto dto, String userEmail);

    List<RequestResponse> getMyRequests(String userEmail);

    List<RequestResponse> getAllOpenRequests(String category);

    List<RequestResponse> searchOpenRequests(String keyword,
                                             String category,
                                             BigDecimal budgetMin,
                                             BigDecimal budgetMax,
                                             String sort,
                                             Long viewerUserId);

    RequestResponse getRequestById(Long id);

    RequestResponse getRequestDetailForFreelancer(Long id, Long viewerUserId);

    ServiceRequest getActiveRequestEntityById(Long id);

    RequestResponse updateRequest(Long id, UpdateRequestDto dto, String userEmail);

    RequestResponse closeRequest(Long id, String userEmail);

    void deleteRequest(Long id, String userEmail);
}
